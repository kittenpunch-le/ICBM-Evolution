package icbm.evo.blast;

import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.explosive.BlastContext;
import icbm.evo.reg.ICBMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** Freezes the land and everything living on it. */
public class BlastEndothermic extends BlastBeam {
    public BlastEndothermic(BlastContext context) {
        super(context, ICBMConfig.ENDOTHERMIC_SIZE.get(), 0x004DB3);
    }

    @Override
    protected void changeBlock(BlockPos at, BlockState state, double distance, double closeness) {
        if (!isAffected(distance, closeness)) {
            return;
        }
        FluidState fluid = state.getFluidState();
        if (fluid.is(FluidTags.WATER)) {
            set(at, Blocks.ICE.defaultBlockState());
        } else if (state.is(BlockTags.FIRE)) {
            set(at, Blocks.AIR.defaultBlockState());
        } else if (fluid.is(FluidTags.LAVA)) {
            set(at, fluid.isSource() ? Blocks.OBSIDIAN.defaultBlockState()
                : Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, Math.clamp(fluid.getAmount(), 1, 8)));
        } else if (state.is(Blocks.MAGMA_BLOCK)) {
            set(at, Blocks.STONE.defaultBlockState());
        } else if (state.is(Blocks.NETHERRACK)) {
            set(at, Blocks.DIRT.defaultBlockState());
        } else if (state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL)) {
            set(at, (random.nextBoolean() ? Blocks.SAND : Blocks.GRAVEL).defaultBlockState());
        } else if (state.is(ICBMTags.BEAM_DIRT)) {
            set(at, (random.nextBoolean() ? Blocks.ICE : Blocks.SNOW_BLOCK).defaultBlockState());
        }
        if (random.nextDouble() < closeness) {
            trySnow(at.above());
        }
    }

    private void set(BlockPos at, BlockState state) {
        if (!Protection.canChange(level, at)) {
            return;
        }
        level.setBlock(at, state, Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
    }

    private void trySnow(BlockPos at) {
        BlockState state = level.getBlockState(at);
        BlockState snow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + random.nextInt(7));
        if (state.canBeReplaced() && state.getFluidState().isEmpty() && snow.canSurvive(level, at)) {
            set(at, snow);
        }
    }

    @Override
    protected void onFinish() {
        super.onFinish();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area(radius), mob -> !Protection.isSheltered(mob))) {
            mob.addEffect(new MobEffectInstance(MobEffects.POISON, 10 * 20, 2));
            mob.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 120 * 20, 2));
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120 * 20, 4));
        }
        setTimeOfDay(1200);
    }
}
