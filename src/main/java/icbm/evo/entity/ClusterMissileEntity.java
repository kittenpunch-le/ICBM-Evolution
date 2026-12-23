package icbm.evo.entity;

import icbm.evo.ICBMConfig;
import icbm.evo.missile.ClusterContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Scatters its contents just above the target. */
public class ClusterMissileEntity extends MissileEntity {
    private static final double RELEASE_DISTANCE = 3;

    public ClusterMissileEntity(EntityType<? extends ClusterMissileEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public float getMaxHealth() {
        return ICBMConfig.CLUSTER_HEALTH.get().floatValue();
    }

    @Override
    protected double getBurstHeight() {
        return Math.max(RELEASE_DISTANCE, super.getBurstHeight());
    }

    @Override
    public void detonate(Vec3 at) {
        if (level() instanceof ServerLevel level && !isRemoved()) {
            ejectPassengers();
            Vec3 heading = getHeading();
            discard();
            // Back off a little so nothing spawns inside the block that was hit
            ClusterContents.release(level, at.subtract(heading.scale(0.5)), heading, ClusterContents.get(getStack()), getOwner());
        }
    }
}
