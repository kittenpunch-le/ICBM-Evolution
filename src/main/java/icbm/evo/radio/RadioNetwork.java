package icbm.evo.radio;

import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Passes messages to every loaded receiver in a level. Range is unlimited. Server only. */
public final class RadioNetwork {
    public interface Receiver {
        void onRadioMessage(RadioMessage message);
    }

    private static final Map<Level, Set<Receiver>> RECEIVERS = new WeakHashMap<>();

    public static void add(Level level, Receiver receiver) {
        if (!level.isClientSide) {
            RECEIVERS.computeIfAbsent(level, l -> new LinkedHashSet<>()).add(receiver);
        }
    }

    public static void remove(Level level, Receiver receiver) {
        Set<Receiver> receivers = RECEIVERS.get(level);
        if (receivers != null) {
            receivers.remove(receiver);
        }
    }

    public static void send(Level level, RadioMessage message) {
        if (level.isClientSide || message.channel().isBlank()) {
            return;
        }
        // Copied, because a launch can load or remove machines
        List<Receiver> receivers = new ArrayList<>(RECEIVERS.getOrDefault(level, Set.of()));
        receivers.forEach(r -> r.onRadioMessage(message));
    }

    private RadioNetwork() {
    }
}
