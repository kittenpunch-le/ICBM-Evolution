package icbm.evo.blast;

import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.entity.FlyingBlockEntity;
import icbm.evo.explosive.BlastContext;
import it.unimi.dsi.fastutil.longs.LongArrays;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Lifts blocks and creatures into the sky for two minutes, then drops them. */
public class BlastAntiGravity extends TickingBlast {
    private static final int DURATION = 20 * 60 * 2;

    private BlockScan scan;
    private long[] blocks;
    private int index;
    private final List<FlyingBlockEntity> lifted = new ArrayList<>();

    public BlastAntiGravity(BlastContext context) {
        super(context, ICBMConfig.ANTIGRAVITY_SIZE.get());
    }

    @Override
    protected void onStart(boolean resumed) {
        scan = new BlockScan(blockPos, radius, at -> level.isInWorldBounds(at) && level.isLoaded(at)
            && FlyingBlockEntity.canLaunch(level, at, level.getBlockState(at)));
    }

    @Override
    protected boolean tick() {
        if (blocks == null) {
            if (BlastBudget.run(scan::step)) {
                blocks = scan.result();
                scan = null;
                // Top layers first, in random order within a layer
                LongArrays.shuffle(blocks, new Random(random.nextLong()));
                LongArrays.stableSort(blocks, (a, b) -> Integer.compare(BlockPos.getY(b), BlockPos.getY(a)));
            }
        } else {
            liftNextBlock();
        }
        AABB sky = new AABB(x - radius, y - radius, z - radius, x + radius, y + Math.max(radius, 100), z + radius);
        for (Entity entity : level.getEntities((Entity) null, sky, e -> !(e instanceof FlyingBlockEntity) && !isUntouchable(e) && !Protection.isSheltered(e))) {
            if (entity.getDeltaMovement().y < 0.4) {
                push(entity, new Vec3(0, 0.15, 0));
            }
            entity.fallDistance = 0;
        }
        return age > DURATION;
    }

    private void liftNextBlock() {
        while (index < blocks.length) {
            BlockPos at = BlockPos.of(blocks[index++]);
            FlyingBlockEntity block = FlyingBlockEntity.launch(level, at, entity -> {
                entity.setSpin(50 * random.nextFloat(), 100 * random.nextFloat());
                Vec3 away = new Vec3(at.getX() - x, 0, at.getZ() - z);
                away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize();
                entity.setDeltaMovement(away.x * (1 - random.nextFloat()), 1, away.z * (1 - random.nextFloat()));
                entity.setBlockGravity(0);
                entity.setAirLifetime(DURATION * 2);
            });
            if (block != null) {
                lifted.add(block);
                return;
            }
        }
    }

    @Override
    protected void onFinish() {
        lifted.forEach(block -> block.setBlockGravity(FlyingBlockEntity.DEFAULT_GRAVITY));
    }

    @Override
    public void onCancel() {
        onFinish();
    }
}
