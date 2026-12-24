package icbm.evo.blast;

import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.entity.RedmatterEntity;
import icbm.evo.explosive.BlastContext;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.List;

/** Erases everything in a sphere, except for bedrock unless the config allows it. Also the only cure for red matter. */
public class BlastAntimatter extends TickingBlast {
    /** The sound pulls everything in for this many ticks. Then comes the hit, and nothing may break before it. */
    private static final int BUILD_UP = 28;

    private BlockScan scan;
    private BlockQueue queue;

    public BlastAntimatter(BlastContext context) {
        super(context, ICBMConfig.ANTIMATTER_SIZE.get());
    }

    @Override
    protected void onStart(boolean resumed) {
        if (!resumed) {
            ICBMSounds.play(level, x, y, z, ICBMSounds.ANTIMATTER, 7, 1); // Another pitch would move the hit
        }
        scan = new BlockScan(blockPos, radius, at -> level.isInWorldBounds(at) && level.isLoaded(at) && insideRaggedEdge(at) && !level.getBlockState(at).isAir());
    }

    @Override
    protected boolean tick() {
        if (age == BUILD_UP) {
            annihilate();
        }
        if (scan != null) {
            if (BlastBudget.run(scan::step)) {
                long[] blocks = scan.result();
                scan = null;
                BlockScan.sortByDistance(blocks, blockPos);
                // Take water, lava and sand first or they pour into the hole while it is being dug
                long[] loose = Arrays.stream(blocks).filter(this::isLoose).toArray();
                long[] solid = Arrays.stream(blocks).filter(b -> !isLoose(b)).toArray();
                long[] ordered = Arrays.copyOf(loose, blocks.length);
                System.arraycopy(solid, 0, ordered, loose.length, solid.length);
                queue = new BlockQueue(ordered, this::erase);
            }
            return false;
        }
        return age >= BUILD_UP && BlastBudget.run(queue::step);
    }

    @Override
    protected void onFinish() {
        annihilate();
    }

    private boolean isLoose(long packed) {
        BlockState state = level.getBlockState(BlockPos.of(packed));
        return state.liquid() || state.getBlock() instanceof FallingBlock;
    }

    private boolean insideRaggedEdge(BlockPos at) {
        double max = radius * radius;
        double delta = max - at.distSqr(blockPos);
        double edge = max * 0.05;
        return delta >= edge || random.nextFloat() < delta / edge;
    }

    private void erase(BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (state.isAir() || !state.liquid() && state.getDestroySpeed(level, at) < 0 && !ICBMConfig.ANTIMATTER_BREAKS_BEDROCK.get()
            || !Protection.canChange(level, at)) {
            return;
        }
        int flags = ICBMConfig.BLOCK_UPDATES.get() ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(at, Blocks.AIR.defaultBlockState(), flags | Block.UPDATE_SUPPRESS_DROPS);
    }

    private void annihilate() {
        double range = radius * 2;
        List<RedmatterEntity> holes = level.getEntitiesOfClass(RedmatterEntity.class, area(range * 2));
        holes.forEach(RedmatterEntity::discard);
        if (holes.isEmpty() || ICBMConfig.ANTIMATTER_DAMAGE_ON_REDMATTER_KILL.get()) {
            damageEntities(range, Float.MAX_VALUE);
        }
    }
}
