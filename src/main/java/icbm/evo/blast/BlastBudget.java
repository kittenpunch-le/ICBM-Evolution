package icbm.evo.blast;

import icbm.evo.ICBMConfig;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.function.BooleanSupplier;

/** Shares a fixed slice of each server tick between all large blasts, so several at once do not freeze the game. */
@EventBusSubscriber(modid = icbm.evo.ICBMEvo.MOD_ID)
public final class BlastBudget {
    private static final long MIN_NANOS = 500_000;
    private static long remaining;

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Pre event) {
        remaining = ICBMConfig.BLAST_MS_PER_TICK.get() * 1_000_000L;
    }

    /** Runs steps until the work is done or this tick's time is used up. Returns true when done. */
    public static boolean run(BooleanSupplier step) {
        long start = System.nanoTime();
        long limit = Math.max(MIN_NANOS, remaining);
        boolean done;
        do {
            done = step.getAsBoolean();
        } while (!done && System.nanoTime() - start < limit);
        remaining -= System.nanoTime() - start;
        return done;
    }

    private BlastBudget() {
    }
}
