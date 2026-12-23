package icbm.evo.blast;

import icbm.evo.ICBMConfig;
import icbm.evo.entity.MissileEntity;
import icbm.evo.explosive.BlastContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Punches a tunnel in the direction the explosive points. */
public class BlastBreach extends BlastTNT {
    public BlastBreach(BlastContext context) {
        super(context, 2.5);
        damage(ICBMConfig.BREACHING_DAMAGE.get());
    }

    private Direction findDirection() {
        if (context.direction() != null) {
            return context.direction();
        }
        Entity source = context.source();
        if (source instanceof MissileEntity) {
            Vec3 heading = Vec3.directionFromRotation(-source.getXRot(), -source.getYRot());
            return Direction.getNearest(heading);
        }
        return Direction.DOWN;
    }

    @Override
    protected void collectBlocks() {
        int depth = Math.round(ICBMConfig.BREACHING_DEPTH.get() * context.scale());
        int width = ICBMConfig.BREACHING_WIDTH.get();
        if (depth <= 0) {
            super.collectBlocks();
            return;
        }
        Direction dir = findDirection();
        double maxEnergy = ICBMConfig.BREACHING_ENERGY.get();
        for (int a = -width; a <= width; a++) {
            for (int b = -width; b <= width; b++) {
                BlockPos start = switch (dir.getAxis()) {
                    case X -> blockPos.offset(0, a, b);
                    case Y -> blockPos.offset(a, 0, b);
                    case Z -> blockPos.offset(b, a, 0);
                };
                double energy = maxEnergy - maxEnergy * (Math.abs(a) + Math.abs(b)) * ICBMConfig.BREACHING_ENERGY_SPREAD.get();
                for (int i = 0; i < depth && energy > 0; i++) {
                    BlockPos at = start.relative(dir, i);
                    BlockState state = level.getBlockState(at);
                    if (state.isAir()) {
                        energy *= 1 - ICBMConfig.BREACHING_ENERGY_AIR.get();
                        continue;
                    }
                    if (state.getDestroySpeed(level, at) < 0) {
                        break;
                    }
                    float cost = resistance(at, state);
                    if (cost < energy) {
                        energy -= cost;
                        affected.add(at);
                    }
                }
            }
        }
    }
}
