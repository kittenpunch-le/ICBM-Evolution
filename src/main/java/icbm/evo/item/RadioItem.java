package icbm.evo.item;

import icbm.evo.radio.RadioDevice;
import icbm.evo.reg.ICBMComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelReader;

import java.util.List;

/** Copies the channel of a machine it is used on. */
public abstract class RadioItem extends Item {
    protected RadioItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static String getChannel(ItemStack stack) {
        return stack.getOrDefault(ICBMComponents.RADIO_CHANNEL, "");
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (context.getLevel().getBlockEntity(context.getClickedPos()) instanceof RadioDevice device) {
            if (!context.getLevel().isClientSide) {
                String channel = device.getRadio().getChannel();
                stack.set(ICBMComponents.RADIO_CHANNEL, channel);
                if (context.getPlayer() != null) {
                    context.getPlayer().displayClientMessage(Component.translatable("info.icbm_evo.radio.set", channel), true);
                }
            }
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String channel = getChannel(stack);
        if (channel.isEmpty()) {
            lines.add(Component.translatable("info.icbm_evo.radio.none").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            lines.add(Component.translatable("info.icbm_evo.radio.channel", channel).withStyle(ChatFormatting.GRAY));
        }
    }
}
