package icbm.evo.item;

import icbm.evo.radio.RadioMessage;
import icbm.evo.radio.RadioNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Fires every machine on its channel. */
public class RemoteDetonatorItem extends RadioItem {
    public RemoteDetonatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (getChannel(stack).isEmpty()) {
                player.displayClientMessage(Component.translatable("info.icbm_evo.radio.none"), true);
            } else {
                RadioNetwork.send(level, RadioMessage.trigger(getChannel(stack), player, m -> player.displayClientMessage(m, true)));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
