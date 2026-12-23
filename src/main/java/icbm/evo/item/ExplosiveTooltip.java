package icbm.evo.item;

import icbm.evo.explosive.Explosive;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.util.GpsData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

final class ExplosiveTooltip {
    private static final int REDMATTER_LINES = 11;
    private static final long MINUTE = 60_000;

    static void add(Explosive explosive, ItemStack stack, List<Component> lines) {
        lines.add(Component.translatable("info.icbm_evo.tier").append(": ").withStyle(ChatFormatting.DARK_RED).append(explosive.getTier().getDisplayName()));
        if (explosive == Explosive.REDMATTER) {
            long line = System.currentTimeMillis() / MINUTE % REDMATTER_LINES;
            lines.add(Component.translatable("explosive.icbm_evo.redmatter.info." + line).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(explosive.getInfo().withStyle(ChatFormatting.GRAY));
        }
        if (explosive == Explosive.ENDER) {
            GpsData gps = stack.get(ICBMComponents.GPS);
            lines.add((gps == null ? Component.translatable("info.icbm_evo.gps.empty") : gps.describe().copy()).withStyle(ChatFormatting.GRAY));
        }
    }

    private ExplosiveTooltip() {
    }
}
