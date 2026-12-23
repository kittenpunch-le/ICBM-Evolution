package icbm.evo.item;

import icbm.evo.ICBMConfig;
import icbm.evo.reg.ICBMComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.energy.ComponentEnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;

public class BatteryItem extends Item {
    public BatteryItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static IEnergyStorage createStorage(ItemStack stack) {
        return new ComponentEnergyStorage(stack, ICBMComponents.ENERGY.get(), ICBMConfig.BATTERY_CAPACITY.get(), ICBMConfig.BATTERY_INPUT.get(), ICBMConfig.BATTERY_OUTPUT.get());
    }

    public ItemStack charged() {
        ItemStack stack = new ItemStack(this);
        stack.set(ICBMComponents.ENERGY, ICBMConfig.BATTERY_CAPACITY.get());
        return stack;
    }

    private static float getCharge(ItemStack stack) {
        return Mth.clamp(stack.getOrDefault(ICBMComponents.ENERGY, 0) / (float) ICBMConfig.BATTERY_CAPACITY.get(), 0, 1);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13 * getCharge(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(getCharge(stack) / 3, 1, 1);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("info.icbm_evo.battery.level", (int) (getCharge(stack) * 100)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("info.icbm_evo.battery.energy", stack.getOrDefault(ICBMComponents.ENERGY, 0), ICBMConfig.BATTERY_CAPACITY.get()).withStyle(ChatFormatting.GRAY));
    }
}
