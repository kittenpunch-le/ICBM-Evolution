package icbm.evo.item;

import icbm.evo.entity.HeldItemMissileEntity;
import icbm.evo.entity.MissileEntity;
import icbm.evo.missile.HeldActionMode;
import icbm.evo.missile.MissileItem;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.reg.ICBMTags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Carries an item and uses it on whatever it hits. */
public class HeldItemMissileItem extends Item implements MissileItem {
    public HeldItemMissileItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public ItemStack filledWith(ItemStack held) {
        ItemStack stack = new ItemStack(this);
        HeldContents.set(stack, held);
        return stack;
    }

    @Override
    public MissileEntity createMissile(Level level, ItemStack stack) {
        HeldItemMissileEntity missile = new HeldItemMissileEntity(ICBMEntities.HELD_ITEM_MISSILE.get(), level);
        missile.setStack(stack);
        return missile;
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return HeldContents.get(stack).getItem() instanceof SwordItem ? getDescriptionId() + ".sword" : getDescriptionId();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return HeldContents.get(stack).isBarVisible();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return HeldContents.get(stack).getBarWidth();
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return HeldContents.get(stack).getBarColor();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ItemStack held = HeldContents.get(stack);
        if (!held.isEmpty()) {
            HeldActionMode mode = stack.getOrDefault(ICBMComponents.HELD_MODE, HeldActionMode.PRIMARY_FIRST);
            lines.add(Component.translatable(getDescriptionId() + ".held_item." + mode.getSerializedName()).withStyle(ChatFormatting.GRAY));
            HeldContents.addTooltip(held, ICBMTags.HELD_ITEM_BANNED, context, lines, flag);
        }
    }
}
