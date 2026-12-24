package icbm.evo.blast;

import icbm.evo.ICBMConfig;
import icbm.evo.entity.FlyingBlockEntity;
import icbm.evo.explosive.BlastContext;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** A shockwave that spreads out, stripping blocks and throwing everyone back. */
public class BlastSonic extends TickingBlast {
    /** The sound goes silent for a blink. The wave starts this many ticks after it. */
    private static final int BUILD_UP = 10;

    private RayScan rays;
    private long[] blocks;
    private int index;

    public BlastSonic(BlastContext context) {
        super(context, ICBMConfig.SONIC_SIZE.get());
    }

    @Override
    protected void onStart(boolean resumed) {
        rays = new RayScan(this, radius, radius * 2);
        if (!resumed) {
            ICBMSounds.play(level, x, y, z, ICBMSounds.SONICWAVE, 4, 1); // Another pitch would move the hit
        }
    }

    @Override
    protected boolean tick() {
        if (blocks == null && BlastBudget.run(rays::step)) {
            blocks = rays.result();
            BlockScan.sortByDistance(blocks, blockPos);
        }
        if (age < BUILD_UP) {
            return false;
        }
        int wave = Math.max(1, age - BUILD_UP);
        if (blocks != null && age % 4 == 0) {
            while (index < blocks.length && BlockScan.distance(blocks[index], blockPos) <= (long) wave * wave) {
                BlockPos at = BlockPos.of(blocks[index++]);
                if (random.nextFloat() >= 0.1 || isExplosiveBlock(level.getBlockState(at)) || FlyingBlockEntity.launch(level, at, null) == null) {
                    clearBlock(at, Block.UPDATE_ALL);
                }
            }
        }
        for (Entity entity : entitiesWithin(2 * wave)) {
            Vec3 away = entity.position().subtract(pos);
            double distance = away.length();
            if (isUntouchable(entity) || distance < 1.0E-4) {
                continue;
            }
            Vec3 force = away.scale(Math.max(0, 1 - distance / radius) * 3 / distance);
            if (force.lengthSqr() > 0) {
                push(entity, new Vec3(force.x * random.nextFloat() * 0.2, Math.abs(force.y * random.nextFloat()), force.z * random.nextFloat() * 0.2));
            }
        }
        // Ends once the wave has passed over every block it is going to remove
        return blocks != null && wave > radius && (index >= blocks.length || wave > radius * 2);
    }
}
