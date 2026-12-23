package icbm.evo.entity;

import icbm.evo.util.Protection;
import icbm.evo.util.VecCodecs;
import icbm.evo.compat.MekanismPortals;
import icbm.evo.reg.ICBMDamage;
import icbm.evo.reg.ICBMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Base for everything the mod throws. The server moves it and clients follow.
 * Yaw and pitch use the same convention as arrows, see {@link #headingOf}.
 */
public abstract class ICBMProjectile extends Projectile {
    public static final float DEFAULT_GRAVITY = 0.05F;
    private static final int OWNER_GRACE_TICKS = 5;

    protected int inGroundLifetime = 20 * 60;
    protected int inAirLifetime = 20 * 60;
    protected int ticksInGround;
    protected int ticksInAir;
    @Nullable
    protected BlockPos groundPos;
    @Nullable
    protected BlockState groundState;

    /** Where it waits for a teleporter of another mod. */
    @Nullable
    private Vec3 portalStop;

    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw, lerpPitch;

    protected ICBMProjectile(EntityType<? extends ICBMProjectile> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    /** Direction a pair of projectile angles points in. */
    public static Vec3 headingOf(float yaw, float pitch) {
        float horizontal = Mth.cos(pitch * Mth.DEG_TO_RAD);
        return new Vec3(Mth.sin(yaw * Mth.DEG_TO_RAD) * horizontal, Mth.sin(pitch * Mth.DEG_TO_RAD), Mth.cos(yaw * Mth.DEG_TO_RAD) * horizontal);
    }

    public Vec3 getHeading() {
        return headingOf(getYRot(), getXRot());
    }

    /** Points along a direction at once, with no smoothing. */
    public void faceTowards(Vec3 direction) {
        setYRot((float) (Mth.atan2(direction.x, direction.z) * Mth.RAD_TO_DEG));
        setXRot((float) (Mth.atan2(direction.y, direction.horizontalDistance()) * Mth.RAD_TO_DEG));
        yRotO = getYRot();
        xRotO = getXRot();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                lerpPositionAndRotationStep(lerpSteps--, lerpX, lerpY, lerpZ, lerpYaw, lerpPitch);
            }
            return;
        }
        if (isRemoved()) {
            return;
        }
        checkInGround();
        if (groundState != null) {
            ticksInGround++;
            if (shouldExpire()) {
                expire();
            }
            return;
        }
        ticksInAir++;
        if (shouldExpire()) {
            expire();
            return;
        }
        leavePortal();
        HitResult hit = findHit();
        portalStop = MekanismPortals.findEntry(level(), position(), hit == null ? position().add(getDeltaMovement()) : hit.getLocation());
        if (portalStop != null) {
            setPos(portalStop);
            return;
        }
        if (hit != null && !ignoresImpact(hit) && !EventHooks.onProjectileImpact(this, hit)) {
            if (hit instanceof EntityHitResult entityHit) {
                hitEntity(entityHit);
            } else if (hit instanceof BlockHitResult blockHit) {
                hitBlock(blockHit);
            }
        }
        if (!isRemoved()) {
            move();
        }
    }

    /** If the last stop has moved it somewhere else, then it is in the frame at the other end now. */
    private void leavePortal() {
        if (portalStop != null && portalStop.distanceToSqr(position()) > 1) {
            setDeltaMovement(MekanismPortals.turnToExit(level(), position(), getDeltaMovement()));
            faceTowards(getDeltaMovement());
        }
        portalStop = null;
    }

    protected void checkInGround() {
        BlockPos at = groundPos != null ? groundPos : blockPosition();
        BlockState state = level().getBlockState(at);
        boolean wasInGround = groundState != null;
        if (wasInGround && state == groundState) {
            return;
        }
        groundState = null;
        groundPos = null;
        if (!state.isAir()) {
            VoxelShape shape = state.getCollisionShape(level(), at);
            if (!shape.isEmpty() && shape.bounds().move(at).contains(position())) {
                groundPos = at.immutable();
                groundState = state;
            }
        }
        if (wasInGround && groundState == null) {
            setDeltaMovement(getDeltaMovement().multiply(random.nextFloat() * 0.2, random.nextFloat() * 0.2, random.nextFloat() * 0.2));
            ticksInGround = 0;
            ticksInAir = 0;
        }
    }

    @Nullable
    private HitResult findHit() {
        Vec3 motion = getDeltaMovement();
        double speed = motion.length();
        if (speed < 1.0E-7) {
            return null;
        }
        Vec3 start = position();
        // Look one block further than the next move, so walls are noticed early
        BlockHitResult blockHit = level().clip(new ClipContext(start, start.add(motion.scale((speed + 1) / speed)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean hitBlock = blockHit.getType() != HitResult.Type.MISS;
        Vec3 end = hitBlock ? blockHit.getLocation() : start.add(motion);

        Entity closest = null;
        Vec3 closestPoint = null;
        double closestDistance = Double.MAX_VALUE;
        for (Entity entity : level().getEntities(this, getBoundingBox().expandTowards(motion).inflate(1))) {
            if (!canHitEntity(entity) || entity == getOwner() && ticksInAir < OWNER_GRACE_TICKS) {
                continue;
            }
            AABB box = entity.getBoundingBox().inflate(0.3);
            Optional<Vec3> point = box.contains(start) ? Optional.of(start) : box.clip(start, end);
            if (point.isPresent()) {
                double distance = start.distanceToSqr(point.get());
                if (distance < closestDistance) {
                    closest = entity;
                    closestPoint = point.get();
                    closestDistance = distance;
                }
            }
        }
        if (closest != null) {
            return new EntityHitResult(closest, closestPoint);
        }
        return hitBlock ? blockHit : null;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity.canBeHitByProjectile() && !(entity instanceof PlayerSeatEntity) && !isPassengerOfSameVehicle(entity);
    }

    protected boolean ignoresImpact(HitResult hit) {
        return false;
    }

    private void hitBlock(BlockHitResult hit) {
        BlockPos at = hit.getBlockPos();
        BlockState state = level().getBlockState(at);
        if (state.is(ICBMTags.MISSILE_BREAKS) && state.canEntityDestroy(level(), at, this) && mayInteract(level(), at) && Protection.canChange(level(), at)) {
            level().destroyBlock(at, true, this);
            return;
        }
        onHitBlock(hit);
        if (isRemoved()) {
            return;
        }
        groundPos = at;
        groundState = state;
        // Sink in a little so the block is found again next tick
        setPos(hit.getLocation().add(getDeltaMovement().normalize().scale(getBbWidth() / 2)));
        state.entityInside(level(), at, this);
        if (!isRemoved()) {
            onImpactBlock(hit);
            onImpact(hit);
            setDeltaMovement(Vec3.ZERO);
        }
    }

    protected void hitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        float speed = (float) getDeltaMovement().length();
        float damage = getImpactDamage(target, speed);
        if (damage > 0 && target.hurt(getImpactDamageSource(target), damage) && target instanceof LivingEntity) {
            knockBack(target);
        }
        onImpactEntity(hit);
        if (!isRemoved()) {
            onImpact(hit);
        }
    }

    protected void onImpactBlock(BlockHitResult hit) {
    }

    protected void onImpactEntity(EntityHitResult hit) {
    }

    /** Runs after any impact. Removes the projectile unless overridden. */
    protected void onImpact(HitResult hit) {
        discard();
    }

    protected float getImpactDamage(Entity target, float speed) {
        return Mth.ceil(speed * 2);
    }

    protected DamageSource getImpactDamageSource(Entity target) {
        return ICBMDamage.of(level(), ICBMDamage.PROJECTILE, this, getOwner());
    }

    protected void knockBack(Entity target) {
        Vec3 motion = getDeltaMovement();
        double horizontal = motion.horizontalDistance();
        if (horizontal > 0) {
            target.push(motion.x * 0.6 / horizontal, 0.1, motion.z * 0.6 / horizontal);
            target.hurtMarked = true;
        }
    }

    protected void move() {
        Vec3 next = position().add(getDeltaMovement());
        if (shouldAlignWithMotion()) {
            turnTowardsMotion();
        }
        slowDown();
        if (!level().isClientSide) {
            enterPortals(position(), next);
        }
        setPos(next);
        checkInsideBlocks();
    }

    /** A fast projectile can jump right over a portal within a tick. */
    private void enterPortals(Vec3 from, Vec3 to) {
        BlockGetter.traverseBlocks(from, to, this, (projectile, pos) -> {
            BlockState state = level().getBlockState(pos);
            if (state.getBlock() instanceof Portal) {
                state.entityInside(level(), pos.immutable(), this);
                return this;
            }
            return null;
        }, projectile -> null);
    }

    protected boolean shouldAlignWithMotion() {
        return true;
    }

    protected void turnTowardsMotion() {
        Vec3 motion = getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-8) {
            return;
        }
        float yaw = (float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG);
        setYRot(getYRot() + Mth.wrapDegrees(yaw - getYRot()) * getTurnRate());
        setXRot(getXRot() + (pitch - getXRot()) * getTurnRate());
    }

    protected float getTurnRate() {
        return 0.2F;
    }

    protected void slowDown() {
        setDeltaMovement(getDeltaMovement().scale(getDrag()).subtract(0, getDefaultGravity(), 0));
    }

    protected float getDrag() {
        return 0.99F;
    }

    @Override
    protected double getDefaultGravity() {
        return DEFAULT_GRAVITY;
    }

    protected boolean shouldExpire() {
        return ticksInAir >= inAirLifetime || ticksInGround >= inGroundLifetime || getY() < level().getMinBuildHeight() - 100;
    }

    protected void expire() {
        ejectPassengers();
        discard();
    }

    public int getTicksInAir() {
        return ticksInAir;
    }

    /** Starts out turned the right way, instead of swinging there from lying flat. */
    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        yRotO = getYRot();
        xRotO = getXRot();
    }

    /** Others turn towards their first motion here, but a missile stands on its pad for a while without any. The server sends the rotation. */
    @Override
    public void lerpMotion(double x, double y, double z) {
        setDeltaMovement(x, y, z);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpPitch = pitch;
        lerpSteps = Math.max(1, steps);
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpX : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpY : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpZ : getZ();
    }

    @Override
    public float lerpTargetXRot() {
        return lerpSteps > 0 ? (float) lerpPitch : getXRot();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? (float) lerpYaw : getYRot();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 256 * getViewScale();
        return distance < range * range;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ticks_in_air", ticksInAir);
        tag.putInt("ticks_in_ground", ticksInGround);
        VecCodecs.put(tag, "portal_stop", portalStop);
        if (groundPos != null && groundState != null) {
            tag.put("ground_pos", NbtUtils.writeBlockPos(groundPos));
            tag.put("ground_state", NbtUtils.writeBlockState(groundState));
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ticksInAir = tag.getInt("ticks_in_air");
        ticksInGround = tag.getInt("ticks_in_ground");
        portalStop = VecCodecs.get(tag, "portal_stop");
        NbtUtils.readBlockPos(tag, "ground_pos").ifPresent(pos -> {
            groundPos = pos;
            groundState = NbtUtils.readBlockState(level().holderLookup(net.minecraft.core.registries.Registries.BLOCK), tag.getCompound("ground_state"));
        });
    }
}
