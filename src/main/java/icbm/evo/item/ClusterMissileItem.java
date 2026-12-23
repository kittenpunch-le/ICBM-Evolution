package icbm.evo.item;

import icbm.evo.entity.ClusterMissileEntity;
import icbm.evo.entity.MissileEntity;
import icbm.evo.missile.ClusterContents;
import icbm.evo.missile.MissileItem;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ClusterMissileItem extends Item implements MissileItem {
    public ClusterMissileItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public MissileEntity createMissile(Level level, ItemStack stack) {
        ClusterMissileEntity missile = new ClusterMissileEntity(ICBMEntities.CLUSTER_MISSILE.get(), level);
        missile.setStack(stack);
        return missile;
    }

    public ItemStack filledWith(ItemStack content, int count) {
        ItemStack stack = new ItemStack(this);
        ClusterContents.set(stack, List.of(content.copyWithCount(count)));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        List<ItemStack> contents = ClusterContents.get(stack);
        if (contents.isEmpty()) {
            return;
        }
        lines.add(Component.translatable("projectile.icbm_evo.holder.held.multiple"));
        Map<Component, Integer> counts = new LinkedHashMap<>();
        boolean banned = false;
        for (ItemStack item : contents) {
            Component name = item.getHoverName();
            if (!ClusterContents.isAllowed(item)) {
                banned = true;
                name = Component.translatable("projectile.icbm_evo.holder.disabled.prefix", name);
            }
            counts.merge(name, item.getCount(), Integer::sum);
        }
        counts.forEach((name, count) -> lines.add(Component.literal("  " + count + " x ").append(name).withStyle(ChatFormatting.GRAY)));
        if (banned) {
            lines.add(Component.translatable("projectile.icbm_evo.holder.disabled.config"));
        }
    }
}
