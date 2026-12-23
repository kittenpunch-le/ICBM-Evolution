package icbm.evo.machine.launcher;

import net.minecraft.world.phys.Vec3;

/** A machine that fires missiles. */
public interface Launcher {
    /** What would happen right now if it was told to fire. */
    LaunchStatus check(LaunchOrder order);

    LaunchStatus launch(LaunchOrder order);

    /** How far from the target a missile can land. */
    default float getInaccuracy(Vec3 target, int launchers) {
        return 0;
    }
}
