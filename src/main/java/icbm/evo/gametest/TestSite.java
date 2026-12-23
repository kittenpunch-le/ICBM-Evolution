package icbm.evo.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** A loaded piece of world far away from everything else, for tests that blow things up or fly far. */
final class TestSite {
    private static int count;
    /** The test world is kept between runs, so every run goes somewhere new. */
    private static final int RUN = java.util.concurrent.ThreadLocalRandom.current().nextInt(-1200, 1200) * 16_000 + 8;

    final GameTestHelper helper;
    final ServerLevel level;
    final BlockPos origin;
    final int radius;

    /** Radius is in chunks. */
    TestSite(GameTestHelper helper, int radius) {
        this.helper = helper;
        this.level = helper.getLevel();
        this.radius = radius;
        // Far enough apart for launchers and radars not to notice each other
        this.origin = new BlockPos(20_000 * ++count + 8, 100, RUN);
        ChunkPos center = new ChunkPos(origin);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                level.setChunkForced(center.x + x, center.z + z, true);
                level.getChunk(center.x + x, center.z + z);
            }
        }
        // Entities can only be found once the chunks tick, which normally takes a while
        long giveUp = System.nanoTime() + 30_000_000_000L;
        while (!isReady() && System.nanoTime() < giveUp) {
            level.getChunkSource().tick(() -> true, false);
            while (level.getChunkSource().pollTask()) {
                Thread.onSpinWait();
            }
            Thread.yield();
        }
        helper.assertTrue(isReady(), "Chunks did not load");
    }

    private boolean isReady() {
        ChunkPos center = new ChunkPos(origin);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (!level.isPositionEntityTicking(new ChunkPos(center.x + x, center.z + z).getWorldPosition())) {
                    return false;
                }
            }
        }
        return true;
    }

    Vec3 center() {
        return origin.getCenter();
    }

    /** Fills a box around the origin, given as offsets. */
    TestSite fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(x1, y1, z1), origin.offset(x2, y2, z2))) {
            level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return this;
    }

    /** Solid ground with its surface right below the origin. */
    TestSite ground(int size, int depth, Block block) {
        return fill(-size, -depth, -size, size, -1, size, block);
    }

    int count(int size, Block block) {
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-size, -size, -size), origin.offset(size, size, size))) {
            if (level.getBlockState(pos).is(block)) {
                found++;
            }
        }
        return found;
    }

    boolean isAir(int x, int y, int z) {
        return level.getBlockState(origin.offset(x, y, z)).isAir();
    }

    <T extends Entity> List<T> entities(Class<T> type, double range) {
        return level.getEntitiesOfClass(type, new AABB(origin).inflate(range));
    }

    /** Ends the test and lets the chunks go. */
    void done() {
        ChunkPos center = new ChunkPos(origin);
        entities(Entity.class, radius * 16).forEach(Entity::discard);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                level.setChunkForced(center.x + x, center.z + z, false);
            }
        }
        helper.succeed();
    }
}
