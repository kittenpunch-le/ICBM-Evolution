package icbm.evo.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A spot that keeps smoking for a while. */
public class SmokeEntity extends Entity {
    private int ticksToLive = 100;

    public SmokeEntity(EntityType<? extends SmokeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setTicksToLive(int ticks) {
        ticksToLive = ticks;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            int count = 3 + random.nextInt(4);
            for (int i = 0; i < count; i++) {
                level().addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true,
                    getX() + random.nextGaussian() * 0.2, getY() + random.nextFloat(), getZ() + random.nextGaussian() * 0.2,
                    random.nextGaussian() * 0.01, 0.05 + random.nextFloat() * 0.1, random.nextGaussian() * 0.01);
            }
        } else if (ticksToLive-- <= 0) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ticksToLive = tag.getInt("ticks_to_live");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("ticks_to_live", ticksToLive);
    }
}
