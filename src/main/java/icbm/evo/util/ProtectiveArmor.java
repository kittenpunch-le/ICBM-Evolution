package icbm.evo.util;

import icbm.evo.ICBMConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** How well worn armour keeps out gas and radiation, from 0 to 1. Ratings come from the config. */
public final class ProtectiveArmor {
    public static float getRating(LivingEntity entity) {
        if (ICBMConfig.PROTECTION_REQUIRES_HELMET.get() && entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            return 0;
        }
        float total = 0;
        for (ItemStack stack : entity.getArmorSlots()) {
            if (!stack.isEmpty()) {
                total += getRating(stack);
            }
        }
        return Math.min(1, total);
    }

    private static float getRating(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        for (String entry : ICBMConfig.ARMOR_RATINGS.get()) {
            int split = entry.indexOf('=');
            if (split > 0 && entry.substring(0, split).trim().equals(id)) {
                try {
                    return Math.clamp(Float.parseFloat(entry.substring(split + 1).trim()), 0, 1);
                } catch (NumberFormatException e) {
                    return 0;
                }
            }
        }
        return 0;
    }

    private ProtectiveArmor() {
    }
}
