package icbm.evo.blast;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArrays;
import net.minecraft.core.BlockPos;

import java.util.function.Predicate;

/** Collects matching blocks inside a sphere, a slice at a time. */
public class BlockScan {
    private final BlockPos center;
    private final int radius;
    private final Predicate<BlockPos> filter;
    private final LongArrayList found = new LongArrayList();
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private int dx, dz;

    public BlockScan(BlockPos center, double radius, Predicate<BlockPos> filter) {
        this.center = center;
        this.radius = (int) Math.ceil(radius);
        this.filter = filter;
        this.dx = -this.radius;
        this.dz = -this.radius;
    }

    /** Scans one column. Returns true once every column was scanned. */
    public boolean step() {
        if (dx > radius) {
            return true;
        }
        int flat = dx * dx + dz * dz;
        int max = radius * radius;
        if (flat <= max) {
            int height = (int) Math.sqrt(max - flat);
            for (int dy = -height; dy <= height; dy++) {
                cursor.setWithOffset(center, dx, dy, dz);
                if (filter.test(cursor)) {
                    found.add(cursor.asLong());
                }
            }
        }
        if (++dz > radius) {
            dz = -radius;
            dx++;
        }
        return dx > radius;
    }

    public long[] result() {
        return found.toLongArray();
    }

    public static void sortByDistance(long[] blocks, BlockPos center) {
        LongArrays.quickSort(blocks, (a, b) -> Long.compare(distance(a, center), distance(b, center)));
    }

    public static long distance(long packed, BlockPos center) {
        long x = BlockPos.getX(packed) - center.getX(), y = BlockPos.getY(packed) - center.getY(), z = BlockPos.getZ(packed) - center.getZ();
        return x * x + y * y + z * z;
    }
}
