package icbm.evo.explosive;

import icbm.evo.reg.ICBMComponents;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** An item that carries one of the mod's explosives. */
public interface ExplosiveItem {
    Explosive getExplosive();

    @Nullable
    static Explosive of(ItemStack stack) {
        return stack.getItem() instanceof ExplosiveItem item ? item.getExplosive() : null;
    }

    /** Sets off whatever the stack carries. Returns false if there was nothing, or something blocked it. */
    static boolean detonate(ItemStack stack, BlastContext context) {
        Explosive explosive = of(stack);
        return explosive != null && explosive.detonate(context.targeting(stack.get(ICBMComponents.GPS)));
    }
}
