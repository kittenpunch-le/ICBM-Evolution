package icbm.evo.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Rises for half a minute, then sinks and may pop at any time. */
public class BalloonEntity extends CargoEntity {
    private static final float POP_CHANCE = 0.05F;

    private int liftTicks = 20 * 30;

    public BalloonEntity(EntityType<? extends BalloonEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !isRemoved()) {
            if (liftTicks > 0) {
                liftTicks--;
            } else if (random.nextFloat() <= POP_CHANCE) {
                release();
            }
        }
    }

    @Override
    protected double getDefaultGravity() {
        return liftTicks > 0 ? -0.02 : 0.005;
    }

    @Override
    protected float getDrag() {
        return 0.9F;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("lift_ticks", liftTicks);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        liftTicks = tag.getInt("lift_ticks");
    }
}
