package icbm.evo.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The pillar of light over exothermic and endothermic blasts. */
public class LightBeamEntity extends Entity {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(LightBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(LightBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> GLOW = SynchedEntityData.defineId(LightBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET = SynchedEntityData.defineId(LightBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final float STEP = 0.05F;
    private static final int MAX_AGE = 20 * 60 * 5;

    private float progress, progressO;
    private boolean dying;

    public LightBeamEntity(EntityType<? extends LightBeamEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public void configure(int color, float size, float glow) {
        entityData.set(COLOR, color);
        entityData.set(SIZE, size);
        entityData.set(GLOW, glow);
    }

    /** How far along the beam should grow, from 0 to 1. */
    public void setTarget(float target) {
        entityData.set(TARGET, target);
    }

    /** Shrinks to nothing and goes away. */
    public void die() {
        dying = true;
        setTarget(0);
    }

    public int getColor() {
        return entityData.get(COLOR);
    }

    public float getSize() {
        return entityData.get(SIZE);
    }

    public float getGlow() {
        return entityData.get(GLOW);
    }

    public float getProgress(float partialTick) {
        return Mth.lerp(partialTick, progressO, progress);
    }

    @Override
    public void tick() {
        super.tick();
        progressO = progress;
        progress = Mth.approach(progress, entityData.get(TARGET), STEP);
        if (!level().isClientSide && (dying && progress <= 0 || tickCount > MAX_AGE)) {
            discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COLOR, 0xFFFFFF);
        builder.define(SIZE, 1F);
        builder.define(GLOW, 2F);
        builder.define(TARGET, 0F);
    }

    /** The blast makes a new beam when it is loaded again, so this one is not saved. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
