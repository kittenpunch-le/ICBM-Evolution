package icbm.evo.missile;

import icbm.evo.entity.MissileEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An item that launchers accept and turn into a flying missile. */
public interface MissileItem {
    MissileEntity createMissile(Level level, ItemStack stack);

    static boolean isMissile(ItemStack stack) {
        return stack.getItem() instanceof MissileItem;
    }
}
