package icbm.evo.item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Fired on the server before a player defuses something. */
public class DefuseEvent extends PlayerEvent implements ICancellableEvent {
    private final Entity explosive;

    public DefuseEvent(Player player, Entity explosive) {
        super(player);
        this.explosive = explosive;
    }

    public Entity getExplosive() {
        return explosive;
    }
}
