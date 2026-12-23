package icbm.evo.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import javax.annotation.Nullable;

/**
 * Helps projectiles through Mekanism's teleporters. Those move everything that is inside of their frame, but only look once a tick,
 * and a missile is long gone by then. So it waits inside for a tick. Needs none of Mekanism's code.
 */
public final class MekanismPortals {
    private static final String MOD_ID = "mekanism";
    private static final ResourceLocation TELEPORTER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "teleporter"), FRAME = ResourceLocation.fromNamespaceAndPath(MOD_ID, "teleporter_frame");
    /** The two blocks next to the teleporter are the inside, and the third one belongs to the frame again. */
    private static final int INSIDE = 2;

    /** The first place inside of a teleporter frame along the way, unless it starts there. */
    @Nullable
    public static Vec3 findEntry(Level level, Vec3 from, Vec3 to) {
        if (!ModList.get().isLoaded(MOD_ID)) {
            return null;
        }
        BlockPos start = BlockPos.containing(from);
        if (isInside(level, start)) {
            return null;
        }
        return BlockGetter.traverseBlocks(from, to, level, (l, pos) -> isInside(l, pos) ? Vec3.atCenterOf(pos) : null, l -> null);
    }

    private static boolean isInside(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir()) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            for (int distance = 1; distance <= INSIDE; distance++) {
                BlockPos teleporter = pos.relative(direction.getOpposite(), distance);
                if (is(level, teleporter, TELEPORTER) && is(level, teleporter.relative(direction, INSIDE + 1), FRAME)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean is(Level level, BlockPos pos, ResourceLocation block) {
        return BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).equals(block);
    }

    /** Turns a motion so that it leads out of the frame and not into its side. */
    public static Vec3 turnToExit(Level level, Vec3 at, Vec3 motion) {
        BlockPos pos = BlockPos.containing(at);
        Direction.Axis blocked = Math.abs(motion.x) > Math.abs(motion.z) ? Direction.Axis.X : Direction.Axis.Z;
        Direction side = Direction.fromAxisAndDirection(blocked, Direction.AxisDirection.POSITIVE);
        if (is(level, pos.relative(side), FRAME) || is(level, pos.relative(side.getOpposite()), FRAME)) {
            return new Vec3(motion.z, motion.y, motion.x);
        }
        return motion;
    }

    private MekanismPortals() {
    }
}
