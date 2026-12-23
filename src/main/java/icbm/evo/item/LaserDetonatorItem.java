package icbm.evo.item;

import icbm.evo.radio.RadioMessage;
import icbm.evo.radio.RadioNetwork;
import icbm.evo.util.GpsData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Tells every machine on its channel to fire at whatever the player is looking at. */
public class LaserDetonatorItem extends RadioItem {
    public static final int RANGE = 200;
    private static final int COOLDOWN = 20;

    public LaserDetonatorItem(Properties properties) {
        super(properties);
    }

    /** What the player looks at within range, or null. */
    @javax.annotation.Nullable
    static BlockHitResult trace(Player player, double range) {
        return player.pick(range, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS ? hit : null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        BlockHitResult hit = trace(player, RANGE);
        if (hit == null) {
            player.displayClientMessage(Component.translatable(getDescriptionId() + ".laser.missed", RANGE), true);
        } else if (getChannel(stack).isEmpty()) {
            player.displayClientMessage(Component.translatable("info.icbm_evo.radio.none"), true);
        } else {
            Vec3 at = hit.getLocation();
            player.displayClientMessage(Component.translatable(getDescriptionId() + ".target", GpsData.format(at.x), GpsData.format(at.y), GpsData.format(at.z)), false);
            RadioNetwork.send(level, RadioMessage.triggerAt(getChannel(stack), at, player, m -> player.displayClientMessage(m, true)));
        }
        return InteractionResultHolder.consume(stack);
    }
}
