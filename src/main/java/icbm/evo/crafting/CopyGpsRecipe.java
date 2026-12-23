package icbm.evo.crafting;

import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.item.RadarGunItem;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.util.GpsData;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Sets the destination of an ender explosive from a laser range finder, which is not used up. */
public class CopyGpsRecipe extends CustomRecipe {
    public CopyGpsRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !craft(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return craft(input);
    }

    private static ItemStack craft(CraftingInput input) {
        if (input.ingredientCount() != 2) {
            return ItemStack.EMPTY;
        }
        GpsData gps = null;
        ItemStack explosive = ItemStack.EMPTY;
        for (ItemStack stack : input.items()) {
            if (stack.getItem() instanceof RadarGunItem) {
                gps = stack.get(ICBMComponents.GPS);
            } else if (ExplosiveItem.of(stack) == Explosive.ENDER) {
                explosive = stack.copyWithCount(1);
            }
        }
        if (gps == null || explosive.isEmpty()) {
            return ItemStack.EMPTY;
        }
        explosive.set(ICBMComponents.GPS, gps);
        return explosive;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int slot = 0; slot < input.size(); slot++) {
            if (input.getItem(slot).getItem() instanceof RadarGunItem) {
                left.set(slot, input.getItem(slot).copyWithCount(1));
            }
        }
        return left;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ICBMRecipes.COPY_GPS.get();
    }
}
