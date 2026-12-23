package icbm.evo.machine;

import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** What a player can change on a machine screen. The value travels as the text that was typed. */
public enum Setting {
    TARGET(true), CHANNEL(false), TOGGLE_RADIO(false), LAUNCH(false), LOCK_HEIGHT(false), GROUP_ID(false), GROUP_INDEX(false), FIRING_DELAY(false),
    ROTATE_SEAT(false), RANGE(false), TRIGGER_RANGE(false), TOGGLE_REDSTONE(false);

    public static final int MAX_LENGTH = 100;
    private static final double MAX_COORDINATE = 30_000_000;

    private final boolean position;

    Setting(boolean position) {
        this.position = position;
    }

    public boolean isPosition() {
        return position;
    }

    @Nullable
    public static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Reads "x, y, z". */
    @Nullable
    public static Vec3 parsePosition(String text) {
        String[] parts = text.split(",");
        if (parts.length != 3) {
            return null;
        }
        double[] values = new double[3];
        try {
            for (int i = 0; i < 3; i++) {
                values[i] = Double.parseDouble(parts[i].trim());
                // Also catches NaN
                if (!(Math.abs(values[i]) <= MAX_COORDINATE)) {
                    return null;
                }
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return new Vec3(values[0], values[1], values[2]);
    }
}
