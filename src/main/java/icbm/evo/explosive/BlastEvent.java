package icbm.evo.explosive;

import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Fired on the server just before an explosive goes off. Cancel it to stop the blast, for example inside a protected area. */
public class BlastEvent extends Event implements ICancellableEvent {
    private final Explosive explosive;
    private final BlastContext context;

    public BlastEvent(Explosive explosive, BlastContext context) {
        this.explosive = explosive;
        this.context = context;
    }

    public Explosive getExplosive() {
        return explosive;
    }

    public BlastContext getContext() {
        return context;
    }
}
