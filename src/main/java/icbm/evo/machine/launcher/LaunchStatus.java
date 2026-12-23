package icbm.evo.machine.launcher;

import net.minecraft.network.chat.Component;

/**
 * Whether a launcher can fire, or what came of trying.
 *
 * @param blocking true if there will be no launch
 */
public record LaunchStatus(Component message, boolean blocking) {
    public static final LaunchStatus
        READY = info("status.ready"),
        LAUNCHED = info("status.launched"),
        AIMING = error("status.firing.aiming"),
        NO_TARGET = error("error.target.none"),
        TOO_CLOSE = error("error.target.min"),
        TOO_FAR = error("error.target.max"),
        NO_POWER = error("error.power"),
        NO_MISSILE = error("error.missile.none"),
        NO_SPACE = error("error.missile.space"),
        SPAWN_FAILED = error("error.missile.spawn");

    private static LaunchStatus info(String key) {
        return new LaunchStatus(Component.translatable("info.icbm_evo.launcher." + key), false);
    }

    private static LaunchStatus error(String key) {
        return new LaunchStatus(Component.translatable("info.icbm_evo.launcher." + key), true);
    }

    static LaunchStatus delayed(int ticks, boolean blocking) {
        return new LaunchStatus(Component.translatable("info.icbm_evo.launcher.status.firing.delayed", ticks), blocking);
    }
}
