package icbm.evo.blast;

import icbm.evo.util.Protection;
import icbm.evo.explosive.BlastContext;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Sets the surroundings alight and melts ice. */
public class BlastFire extends TickingBlast {
    /** The sound sucks in air first. The fireball comes this many ticks later. */
    private static final int BUILD_UP = 9;
    /** How far fire is kept from claims, as it goes on burning by itself. */
    static final int SPREAD = 4;

    public BlastFire(BlastContext context, double size) {
        super(context, size);
    }

    @Override
    protected void onStart(boolean resumed) {
        if (!resumed) {
            ICBMSounds.play(level, x + 0.5, y + 0.5, z + 0.5, ICBMSounds.EXPLOSION_FIRE, 4, 1); // Another pitch would move the hit
        }
    }

    @Override
    protected boolean tick() {
        return age >= BUILD_UP;
    }

    @Override
    protected void onFinish() {
        int rays = (int) radius;
        for (int rx = 0; rx < rays; rx++) {
            for (int ry = 0; ry < rays; ry++) {
                for (int rz = 0; rz < rays; rz++) {
                    if (rx == 0 || rx == rays - 1 || ry == 0 || ry == rays - 1 || rz == 0 || rz == rays - 1) {
                        double span = Math.max(1, rays - 1.0);
                        Vec3 dir = new Vec3(rx / span * 2 - 1, ry / span * 2 - 1, rz / span * 2 - 1);
                        if (dir.lengthSqr() > 0) {
                            castRay(dir.normalize());
                        }
                    }
                }
            }
        }
    }

    private void castRay(Vec3 dir) {
        float energy = radius * (0.7F + random.nextFloat() * 0.6F);
        final float step = 0.3F;
        double px = x, py = y, pz = z;
        for (; energy > 0; energy -= step * 0.75F) {
            BlockPos at = BlockPos.containing(px, py, pz);
            double distance = Math.sqrt(pos.distanceToSqr(px, py, pz));
            if (distance > radius || !level.isInWorldBounds(at)) {
                return;
            }
            BlockState state = level.getBlockState(at);
            if (!state.isAir()) {
                energy -= (resistance(at, state) + 0.3F) * step;
            }
            if (energy > 0 && radius - random.nextFloat() * distance > distance * 0.55 && Protection.canChange(level, at)) {
                if (state.is(BlockTags.ICE)) {
                    level.setBlockAndUpdate(at, Blocks.WATER.defaultBlockState());
                } else if (state.canBeReplaced() && state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE)
                    && BaseFireBlock.getState(level, at).canSurvive(level, at) && !Protection.isNearClaim(level, at, SPREAD)) {
                    level.setBlockAndUpdate(at, BaseFireBlock.getState(level, at));
                }
            }
            px += dir.x * step;
            py += dir.y * step;
            pz += dir.z * step;
        }
    }
}
