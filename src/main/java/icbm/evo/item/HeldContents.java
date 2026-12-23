package icbm.evo.item;

import icbm.evo.reg.ICBMComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;

/** The single item carried by an item holder missile, a parachute or a balloon. */
public final class HeldContents {
    public static ItemStack get(ItemStack holder) {
        return holder.getOrDefault(ICBMComponents.HELD_ITEM, ItemContainerContents.EMPTY).copyOne();
    }

    public static void set(ItemStack holder, ItemStack held) {
        if (held.isEmpty()) {
            holder.remove(ICBMComponents.HELD_ITEM);
        } else {
            holder.set(ICBMComponents.HELD_ITEM, ItemContainerContents.fromItems(List.of(held.copyWithCount(1))));
        }
    }

    static void addTooltip(ItemStack held, TagKey<Item> banned, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.empty());
        lines.add(Component.translatable("projectile.icbm_evo.holder.held"));
        lines.add(held.getHoverName());
        held.getItem().appendHoverText(held, context, lines, flag);
        if (held.is(banned)) {
            lines.add(Component.translatable("projectile.icbm_evo.holder.disabled.config"));
        }
    }

    private HeldContents() {
    }
}
