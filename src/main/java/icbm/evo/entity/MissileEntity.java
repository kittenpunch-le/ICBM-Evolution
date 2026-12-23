package icbm.evo.entity;

import icbm.evo.item.RadarGunItem;
import icbm.evo.ICBMConfig;
import icbm.evo.blast.BlastEmp;
import icbm.evo.blast.EmpReceiver;
import icbm.evo.explosive.Explosive;
import icbm.evo.missile.FlightLogic;
import icbm.evo.missile.RadarMap;
import icbm.evo.reg.ICBMDamage;
import icbm.evo.reg.ICBMSounds;
import icbm.evo.util.VecCodecs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Base of all missiles: flight, health, riding, and what happens when something hits back. */
public abstract class MissileEntity extends ICBMProjectile implements EmpReceiver {
    public enum Engine {OFF, WARMUP, BURNING}

    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(MissileEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Byte> ENGINE = SynchedEntityData.defineId(MissileEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(MissileEntity.class, EntityDataSerializers.FLOAT);
    private static final int TWO_HOURS = 144_000;

    @Nullable
    private Vec3 target;
    /** Goes off this far above the target instead of on it. */
    private double burstHeight;
    @Nullable
    private FlightLogic flight;
    private boolean launched;
    private boolean impacted;

    protected MissileEntity(EntityType<? extends MissileEntity> type, Level level) {
        super(type, level);
        inAirLifetime = TWO_HOURS;
        noCulling = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STACK, ItemStack.EMPTY);
        builder.define(ENGINE, (byte) 0);
        builder.define(HEALTH, 1F);
    }

    // ---- setup

    public void setStack(ItemStack stack) {
        entityData.set(STACK, stack.copyWithCount(1));
        entityData.set(HEALTH, getMaxHealth());
    }

    public ItemStack getStack() {
        return entityData.get(STACK);
    }

    public abstract float getMaxHealth();

    public float getHealth() {
        return entityData.get(HEALTH);
    }

    protected void restoreHealth(float health) {
        entityData.set(HEALTH, health);
    }

    public void setTarget(@Nullable Vec3 target) {
        this.target = target;
    }

    @Nullable
    public Vec3 getTarget() {
        return target;
    }

    public void setBurstHeight(double height) {
        burstHeight = height;
    }

    protected double getBurstHeight() {
        return burstHeight;
    }

    public void setFlightLogic(@Nullable FlightLogic logic) {
        flight = logic;
        if (launched && logic != null) {
            logic.start(this);
        }
    }

    @Nullable
    public FlightLogic getFlightLogic() {
        return flight;
    }

    /** Starts the flight. Set the target and flight logic first. */
    public void launch() {
        launched = true;
        if (flight != null) {
            flight.start(this);
        }
        ICBMSounds.play(level(), getX(), getY(), getZ(), ICBMSounds.MISSILE_LAUNCH, 1, (1 + (random.nextFloat() - random.nextFloat()) * 0.2F) * 0.7F);
    }

    /** Puts the missile at a shooter's eyes, flying the way they look. */
    public void aimFrom(LivingEntity shooter, double speed) {
        setOwner(shooter);
        Vec3 look = shooter.getLookAngle();
        setPos(shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ());
        setDeltaMovement(look.scale(speed));
        faceTowards(look);
    }

    public Engine getEngine() {
        return Engine.values()[Mth.clamp(entityData.get(ENGINE), 0, 2)];
    }

    // ---- flight

    @Override
    public void tick() {
        if (!level().isClientSide && launched && !isRemoved()) {
            checkBurst();
        }
        super.tick();
        if (level().isClientSide) {
            icbm.evo.client.ClientHooks.tickMissile(this);
        }
    }

    private void checkBurst() {
        double range = getBurstHeight();
        if (range > 0 && target != null && ticksInAir > 20) {
            // Check the whole step, a fast missile could skip right past
            Vec3 start = position(), step = getDeltaMovement();
            double t = step.lengthSqr() < 1.0E-8 ? 0 : Mth.clamp(target.subtract(start).dot(step) / step.lengthSqr(), 0, 1);
            if (start.add(step.scale(t)).distanceToSqr(target) <= range * range) {
                detonate(position());
            }
        }
    }

    @Override
    protected void move() {
        if (launched && flight != null) {
            if (flight.isDone() && flight.getNext() != null) {
                flight = flight.getNext();
                flight.start(this);
            }
            flight.tick(this);
            if (isRemoved()) {
                return;
            }
        }
        Engine engine = !launched || flight == null ? Engine.OFF
            : flight.isWarmingUp() ? Engine.WARMUP
            : flight.isEngineRunning() ? Engine.BURNING : Engine.OFF;
        entityData.set(ENGINE, (byte) engine.ordinal());
        super.move();
    }

    @Override
    protected void slowDown() {
        if (flight == null || flight.isFalling()) {
            super.slowDown();
        }
    }

    @Override
    protected boolean shouldAlignWithMotion() {
        return false;
    }

    /** A missile standing in its launcher is not stuck in the ground. */
    @Override
    protected void checkInGround() {
        if (groundState != null || flight == null || flight.isFalling()) {
            super.checkInGround();
        }
    }

    // ---- impact

    /** Does what the missile was built for. Always removes it. */
    public abstract void detonate(Vec3 at);

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && entity != getOwner() && !isRider(entity);
    }

    private boolean isRider(@Nullable Entity entity) {
        return entity != null && (entity.getVehicle() == this || isRider(entity.getVehicle()));
    }

    public boolean hasPlayerRiding() {
        for (Entity passenger : getIndirectPassengers()) {
            if (passenger instanceof Player) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void hitEntity(EntityHitResult hit) {
        if (hit.getEntity() instanceof Chicken chicken && !chicken.isPassenger() && getVehicle() == null) {
            if (chicken.startRiding(this, true)) {
                ICBMSounds.play(level(), chicken.getX(), chicken.getY(), chicken.getZ(), ICBMSounds.MEEP, 2, 1);
            }
            return;
        }
        super.hitEntity(hit);
    }

    @Override
    protected void onImpact(HitResult hit) {
        if (!impacted) {
            impacted = true;
            detonate(hit.getLocation());
        }
    }

    @Override
    protected float getImpactDamage(Entity target, float speed) {
        int damage = Mth.ceil(speed * ICBMConfig.MISSILE_DAMAGE_SCALE.get());
        int limit = ICBMConfig.MISSILE_DAMAGE_LIMIT.get();
        return limit >= 0 ? Math.min(damage, limit) : damage;
    }

    @Override
    protected DamageSource getImpactDamageSource(Entity target) {
        return ICBMDamage.of(level(), ICBMDamage.MISSILE, this, getOwner());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || isInvulnerableTo(source) || source.getEntity() != null && isRider(source.getEntity())) {
            return false;
        }
        float health = getHealth() - amount;
        entityData.set(HEALTH, Math.max(0, health));
        if (health <= 0) {
            ejectPassengers();
            onShotDown(source);
            discard();
        }
        return true;
    }

    /** Fire and explosions set the warhead off, anything else just breaks the missile. */
    protected void onShotDown(DamageSource source) {
        if (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FIRE)) {
            detonate(position());
        }
    }

    @Override
    public void onEmp(BlastEmp emp, Vec3 at) {
        if (!ICBMConfig.EMP_MISSILES.get()) {
            return;
        }
        if (random.nextFloat() <= ICBMConfig.EMP_MISSILE_KILL.get()) {
            discard();
            if (random.nextFloat() <= ICBMConfig.EMP_FUEL_BLOW.get()) {
                level().explode(this, getX(), getY(), getZ(), ICBMConfig.EMP_FUEL_BLOW_STRENGTH.get().floatValue(), Level.ExplosionInteraction.NONE);
            }
        } else if (random.nextFloat() <= ICBMConfig.EMP_ENGINE_KILL.get()) {
            setFlightLogic(new FlightLogic.Coast(0));
        } else if (random.nextFloat() <= ICBMConfig.EMP_MISSILE_TRIGGER.get()) {
            detonate(position());
        }
    }

    // ---- riding

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (RadarGunItem.transferTo(getStack(), player, hand, stack -> entityData.set(STACK, stack))) {
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive() || isPassenger()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide && !player.startRiding(this)) {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0, getEngine() == Engine.OFF ? dimensions.height() / 10 : dimensions.height() / 2 + getDeltaMovement().y, 0);
    }

    // ---- entity plumbing

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level() instanceof ServerLevel) {
            RadarMap.add(this);
        }
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        RadarMap.remove(this);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected Component getTypeName() {
        return getStack().isEmpty() ? super.getTypeName() : getStack().getHoverName();
    }

    @Override
    public ItemStack getPickResult() {
        return getStack().copy();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 512 * getViewScale();
        return distance < range * range;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("stack", getStack().saveOptional(registryAccess()));
        tag.putFloat("health", getHealth());
        tag.putBoolean("launched", launched);
        tag.putDouble("burst_height", burstHeight);
        VecCodecs.put(tag, "target", target);
        if (flight != null) {
            tag.put("flight", flight.save());
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setStack(ItemStack.parseOptional(registryAccess(), tag.getCompound("stack")));
        if (tag.contains("health")) {
            entityData.set(HEALTH, tag.getFloat("health"));
        }
        launched = tag.getBoolean("launched");
        burstHeight = tag.getDouble("burst_height");
        target = VecCodecs.get(tag, "target");
        flight = tag.contains("flight", Tag.TAG_COMPOUND) ? FlightLogic.load(tag.getCompound("flight")) : null;
    }

    protected static float healthOf(@Nullable Explosive explosive) {
        return ICBMConfig.MISSILE_HEALTH[explosive == null ? 0 : explosive.getTier().ordinal()].get();
    }
}
