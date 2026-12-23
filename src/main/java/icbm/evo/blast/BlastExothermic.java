package icbm.evo.blast;

import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.explosive.BlastContext;
import icbm.evo.reg.ICBMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Turns the land into the nether. */
public class BlastExothermic extends BlastBeam {
    private static final int LAVA_SPREAD = 8;
    public BlastExothermic(BlastContext context) {
        super(context, ICBMConfig.EXOTHERMIC_SIZE.get(), 0xB34D00);
    }

    @Override
    protected void changeBlock(BlockPos at, BlockState state, double distance, double closeness) {
        if (state.getFluidState().is(FluidTags.WATER) || state.is(BlockTags.ICE)) {
            set(at, Blocks.AIR);
            return;
        }
        if (!isAffected(distance, closeness)) {
            return;
        }
        if (state.is(ICBMTags.BEAM_PLANTS)) {
            set(at, Blocks.AIR);
            tryFire(at);
        } else if (state.is(ICBMTags.BEAM_ROCK)) {
            if (random.nextFloat() > 0.9) {
                set(at, Protection.isNearClaim(level, at, LAVA_SPREAD) ? Blocks.MAGMA_BLOCK : Blocks.LAVA);
            } else if (random.nextBoolean()) {
                setIfSolid(at.below(), Blocks.MAGMA_BLOCK);
            } else if (random.nextBoolean() || distance <= Math.max(1, radius * 0.1)) {
                placeNetherrack(at);
            }
        } else if (state.is(ICBMTags.BEAM_SAND)) {
            if (random.nextBoolean()) {
                setIfSolid(at.below(), Blocks.SOUL_SAND);
            } else {
                placeNetherrack(at);
            }
        } else if (state.is(ICBMTags.BEAM_DIRT)) {
            placeNetherrack(at);
        }
        if (random.nextDouble() < closeness) {
            tryFire(at.above());
        }
    }

    private void set(BlockPos at, Block block) {
        if (!Protection.canChange(level, at)) {
            return;
        }
        level.setBlock(at, block.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
    }

    private void setIfSolid(BlockPos at, Block block) {
        if (level.getBlockState(at).getDestroySpeed(level, at) >= 0) {
            set(at, block);
        }
    }

    private void placeNetherrack(BlockPos at) {
        set(at, Blocks.NETHERRACK);
        if (random.nextBoolean()) {
            tryFire(at.above());
        }
    }

    private void tryFire(BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (state.canBeReplaced() && state.getFluidState().isEmpty() && BaseFireBlock.getState(level, at).canSurvive(level, at) && Protection.canChange(level, at) && !Protection.isNearClaim(level, at, BlastFire.SPREAD)) {
            level.setBlockAndUpdate(at, BaseFireBlock.getState(level, at));
        }
    }

    @Override
    protected void onFinish() {
        super.onFinish();
        setTimeOfDay(18_000);
    }
}
