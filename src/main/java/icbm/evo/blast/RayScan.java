package icbm.evo.blast;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Shoots rays in every direction to find what a large blast destroys. Works a ray at a time so it can be spread over ticks. */
public class RayScan {
    private static final float STEP_COST = 0.3F * 0.75F * 5;

    private final Blast blast;
    private final double radius;
    private final double energy;
    private final int steps;
    private final LongOpenHashSet found = new LongOpenHashSet();
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private int yaw, pitch;

    public RayScan(Blast blast, double radius, double energy) {
        this.blast = blast;
        this.radius = radius;
        this.energy = energy;
        this.steps = (int) Math.ceil(Math.PI * radius);
    }

    public boolean step() {
        if (yaw >= 2 * steps) {
            return true;
        }
        castRay(Math.PI / steps * yaw, Math.PI / steps * pitch);
        if (++pitch >= steps) {
            pitch = 0;
            yaw++;
        }
        return yaw >= 2 * steps;
    }

    private void castRay(double yaw, double pitch) {
        double power = energy - energy * blast.random.nextFloat() / 2;
        double dx = Math.sin(pitch) * Math.cos(yaw) * 0.5;
        double dy = Math.cos(pitch) * 0.5;
        double dz = Math.sin(pitch) * Math.sin(yaw) * 0.5;
        double px = blast.x, py = blast.y, pz = blast.z;
        long previous = Long.MIN_VALUE;
        for (double travelled = 0; travelled <= radius && power > 0; travelled += 0.5) {
            power -= STEP_COST;
            cursor.set(px, py, pz);
            long packed = cursor.asLong();
            if (packed != previous) {
                previous = packed;
                if (!blast.level.isInWorldBounds(cursor) || !blast.level.isLoaded(cursor)) {
                    return;
                }
                BlockState state = blast.level.getBlockState(cursor);
                if (!state.isAir()) {
                    power -= state.liquid() ? 0.25F : blast.resistance(cursor, state);
                    if (power > 0 && (state.liquid() || state.getDestroySpeed(blast.level, cursor) >= 0)) {
                        found.add(packed);
                    }
                }
            }
            px += dx;
            py += dy;
            pz += dz;
        }
    }

    public long[] result() {
        return found.toLongArray();
    }
}
