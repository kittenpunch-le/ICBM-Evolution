package icbm.evo.entity;

import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.reg.ICBMDamage;
import icbm.evo.reg.ICBMSounds;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/** The black hole left by a red matter blast. Eats blocks and creatures, and starves once there is nothing left in reach. */
public class RedmatterEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(RedmatterEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> OPENING = SynchedEntityData.defineId(RedmatterEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> AUDIBLE = SynchedEntityData.defineId(RedmatterEntity.class, EntityDataSerializers.BOOLEAN);
    /** The sound pulls everything in and goes silent. The hole opens this many ticks after it began. */
    private static final int OPENING_TICKS = 51;
    private static final double MAX_SPEED = 0.5;

    private float maxSize = ICBMConfig.RED_MAX_SIZE.get().floatValue();
    private int digRadius = -1;
    private int removedThisCycle;
    private int emptyCycles = -1;
    private int opening;
    private float shownSize = -1, shownSizeO = -1;
    private final LongArrayList targets = new LongArrayList();

    public RedmatterEntity(EntityType<? extends RedmatterEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        blocksBuilding = true;
    }

    public float getSize() {
        return entityData.get(SIZE);
    }

    /** It is only a dark spot until its sound hits. */
    public void startOpening() {
        opening = OPENING_TICKS;
        entityData.set(OPENING, true);
        if (ICBMConfig.RED_AUDIO.get()) {
            ICBMSounds.play(level(), getX(), getY(), getZ(), ICBMSounds.REDMATTER_OPEN, 7, 1); // Another pitch would move the hit
        }
    }

    /** It is feeding, and the server wants that to be heard. */
    public boolean isAudible() {
        return entityData.get(AUDIBLE);
    }

    /** Client only. Grows and shrinks smoothly. */
    public float getShownSize(float partialTick) {
        return Mth.lerp(partialTick, shownSizeO, shownSize);
    }

    public void setSize(float size) {
        entityData.set(SIZE, Math.max(ICBMConfig.RED_MIN_SIZE.get().floatValue(), size));
    }

    public void setMaxSize(float size) {
        maxSize = size;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            float size = entityData.get(OPENING) ? 0 : getSize();
            shownSizeO = shownSize < 0 ? size : shownSize;
            shownSize = Mth.lerp(0.2F, shownSizeO, size);
            icbm.evo.client.ClientHooks.tickRedmatter(this);
            return;
        }
        if (opening > 0) {
            opening--;
            return;
        }
        entityData.set(OPENING, false);
        entityData.set(AUDIBLE, ICBMConfig.RED_AUDIO.get());
        Vec3 motion = getDeltaMovement();
        if (motion.lengthSqr() > 1.0E-8) {
            motion = motion.scale(0.98);
            if (motion.length() > MAX_SPEED) {
                motion = motion.normalize().scale(MAX_SPEED);
            }
            setDeltaMovement(motion);
            move(MoverType.SELF, motion);
        }
        digBlocks(level);
        pullEntities(level);
        if (ICBMConfig.RED_AUDIO.get() && random.nextInt(8) == 0) {
            float size = getSize();
            ICBMSounds.play(level, getX() + spread(size), getY() + spread(size), getZ() + spread(size), ICBMSounds.COLLAPSE, 5 + random.nextFloat(), 0.6F + random.nextFloat() * 0.4F);
        }
        if (removedThisCycle <= 0) {
            starve();
        }
    }

    private double spread(double range) {
        return (random.nextDouble() * 2 - 1) * range;
    }

    private void starve() {
        float size = getSize();
        if (size > emptyCycles) {
            return;
        }
        if (size <= ICBMConfig.RED_MIN_SIZE.get()) {
            discard();
        } else {
            setSize(size < 1 ? size * 0.9F : size * ICBMConfig.RED_STARVE_SCALE.get().floatValue());
        }
    }

    // ---- blocks

    private void digBlocks(ServerLevel level) {
        if (digRadius < 0 || digRadius > maxSize) {
            setDigRadius((int) Math.floor(getSize()));
        }
        if (targets.isEmpty()) {
            startCycle();
        }
        int rays = 0, edits = 0;
        while (!targets.isEmpty() && rays++ < ICBMConfig.RED_RAYS_PER_TICK.get() && edits < ICBMConfig.RED_EDITS_PER_TICK.get()) {
            BlockPos offset = BlockPos.of(targets.removeLong(targets.size() - 1));
            Vec3 end = position().add(offset.getX(), offset.getY(), offset.getZ());
            BlockHitResult hit = level.clip(new ClipContext(position(), end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, this));
            if (hit.getType() == HitResult.Type.BLOCK && consume(level, hit.getBlockPos())) {
                edits++;
                removedThisCycle++;
                emptyCycles = 0;
            }
        }
    }

    private void startCycle() {
        // Nothing left in reach, so look one block further out. Finding food there resets the hunger
        if (emptyCycles > 0) {
            emptyCycles = 0;
            setDigRadius(digRadius + 1);
        }
        if (removedThisCycle <= 0) {
            emptyCycles++;
        }
        removedThisCycle = 0;
        int r = digRadius;
        for (Direction side : Direction.values()) {
            for (int a = -r; a <= r; a++) {
                for (int b = -r; b <= r; b++) {
                    int dx = side.getStepX() * r, dy = side.getStepY() * r, dz = side.getStepZ() * r;
                    targets.add(switch (side.getAxis()) {
                        case X -> BlockPos.asLong(dx, a, b);
                        case Y -> BlockPos.asLong(a, dy, b);
                        case Z -> BlockPos.asLong(a, b, dz);
                    });
                }
            }
        }
        LongArrays.shuffle(targets.elements(), 0, targets.size(), new Random(random.nextLong()));
    }

    private void setDigRadius(int radius) {
        digRadius = (int) Math.clamp(radius, 1, Math.max(1, maxSize));
        setSize(digRadius);
    }

    private boolean consume(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (Vec3.atCenterOf(pos).distanceTo(position()) >= digRadius + 1 || state.isAir() || !Protection.canChange(level, pos)) {
            return false;
        }
        if (state.liquid() ? state.getFluidState().isSource() && !state.getFluidState().is(FluidTags.WATER) && !state.getFluidState().is(FluidTags.LAVA)
            : state.getDestroySpeed(level, pos) < 0) {
            return false;
        }
        boolean water = state.liquid() && state.getFluidState().is(FluidTags.WATER);
        boolean flew = ICBMConfig.RED_FLYING_BLOCKS.get() && random.nextFloat() > ICBMConfig.RED_FLYING_BLOCK_CHANCE.get()
            && FlyingBlockEntity.launch(level, pos, block -> {
                block.setSpin(50 * random.nextFloat(), 50 * random.nextFloat());
                block.noPhysics = true;
                attract(block);
            }) != null;
        if (!flew) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        if (water) {
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (level.getBlockState(next).is(Blocks.WATER) && Protection.canChange(level, next)) {
                    level.setBlockAndUpdate(next, Blocks.ICE.defaultBlockState());
                }
            }
        }
        return true;
    }

    // ---- entities

    private double getPullRange() {
        return getSize() * ICBMConfig.RED_GRAVITY_SCALE.get();
    }

    private void pullEntities(ServerLevel level) {
        double range = getPullRange();
        for (Entity entity : level.getEntities(this, getBoundingBox().inflate(range), e -> !e.isSpectator() && !(e instanceof Player p && p.getAbilities().invulnerable) && !Protection.isSheltered(e))) {
            if (isRemoved()) {
                return;
            }
            attract(entity);
            if (entity.distanceTo(this) < Math.max(1, ICBMConfig.RED_KILL_SCALE.get() * getSize())) {
                devour(level, entity);
            }
        }
    }

    private void attract(Entity entity) {
        Vec3 towards = position().subtract(entity.position());
        double distance = towards.length();
        if (distance < 1.0E-4 || entity instanceof BlastEntity || entity instanceof LightBeamEntity) {
            return;
        }
        towards = towards.scale(1 / distance);
        if (entity instanceof RedmatterEntity other) {
            // Two black holes circle in on each other, the heavy one barely moving
            double mine = Math.max(1, Math.pow(getSize(), 3)), theirs = Math.max(1, Math.pow(other.getSize(), 3));
            entity.setDeltaMovement(entity.getDeltaMovement().add(towards.scale(mine / (mine + theirs))));
            return;
        }
        double pull = Math.min(1, Math.max(0, 1 - distance / getPullRange()) * getSize() * 0.01);
        entity.push(towards.x * pull, towards.y * pull, towards.z * pull);
        entity.hurtMarked = true;
    }

    private void devour(ServerLevel level, Entity entity) {
        if (entity instanceof RedmatterEntity other) {
            setSize((float) Math.cbrt(Math.pow(getSize(), 3) + Math.pow(other.getSize(), 3)));
            digRadius = (int) Math.clamp(getSize(), 1, Math.max(1, maxSize));
            setDeltaMovement(Vec3.ZERO);
            other.discard();
        } else if (entity instanceof BlastEntity blast) {
            // Antimatter is the one thing that ends a black hole
            if (!(blast.getBlast() instanceof icbm.evo.blast.BlastAntimatter)) {
                blast.cancel();
            }
        } else if (entity instanceof LivingEntity) {
            entity.hurt(ICBMDamage.of(level, ICBMDamage.REDMATTER, this, null), ICBMConfig.RED_DAMAGE.get().floatValue());
        } else {
            ItemStack explosive = getCarriedExplosive(entity);
            entity.discard();
            if (!explosive.isEmpty() && ExplosiveItem.of(explosive) != Explosive.REDMATTER) {
                ExplosiveItem.detonate(explosive, BlastContext.at(level, entity.position()).from(this, null));
            }
            if (entity instanceof FlyingBlockEntity && getSize() < maxSize) {
                setSize(getSize() + 0.05F);
            }
        }
    }

    private static ItemStack getCarriedExplosive(Entity entity) {
        return switch (entity) {
            case MissileEntity missile -> missile.getStack();
            case PrimedExplosiveEntity primed -> primed.getStack();
            case GrenadeEntity grenade -> grenade.getStack();
            case BombCartEntity cart -> cart.getStack();
            case BombletEntity bomblet -> bomblet.getStack();
            default -> ItemStack.EMPTY;
        };
    }

    // ---- entity plumbing

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean ignoreExplosion(net.minecraft.world.level.Explosion explosion) {
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 512 * 512;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 1F);
        builder.define(OPENING, false);
        builder.define(AUDIBLE, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setSize(tag.getFloat("size"));
        maxSize = tag.getFloat("max_size");
        digRadius = tag.getInt("dig_radius");
        emptyCycles = tag.getInt("empty_cycles");
        opening = tag.getInt("opening");
        entityData.set(OPENING, opening > 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("size", getSize());
        tag.putFloat("max_size", maxSize);
        tag.putInt("dig_radius", digRadius);
        tag.putInt("empty_cycles", emptyCycles);
        tag.putInt("opening", opening);
    }
}
