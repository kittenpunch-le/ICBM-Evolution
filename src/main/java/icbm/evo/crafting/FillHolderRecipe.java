package icbm.evo.crafting;

import icbm.evo.item.CargoItem;
import icbm.evo.item.HeldContents;
import icbm.evo.item.HeldItemMissileItem;
import icbm.evo.missile.HeldActionMode;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.reg.ICBMTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Puts an item into an item holder missile, parachute or balloon. */
public class FillHolderRecipe extends CustomRecipe {
    public FillHolderRecipe(CraftingBookCategory category) {
        super(category);
    }

    static boolean isHolder(ItemStack stack) {
        return stack.getItem() instanceof HeldItemMissileItem || stack.getItem() instanceof CargoItem;
    }

    private static boolean accepts(ItemStack holder, ItemStack item) {
        return isHolder(holder) && HeldContents.get(holder).isEmpty()
            && !item.is(holder.getItem() instanceof CargoItem ? ICBMTags.CARGO_BANNED : ICBMTags.HELD_ITEM_BANNED);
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
        ItemStack first = ItemStack.EMPTY, second = ItemStack.EMPTY;
        for (ItemStack stack : input.items()) {
            if (!stack.isEmpty()) {
                if (first.isEmpty()) {
                    first = stack;
                } else {
                    second = stack;
                }
            }
        }
        boolean holderFirst = accepts(first, second);
        if (!holderFirst && !accepts(second, first)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = (holderFirst ? first : second).copyWithCount(1);
        HeldContents.set(result, holderFirst ? second : first);
        if (result.getItem() instanceof HeldItemMissileItem) {
            // Item order picks how the item gets used
            result.set(ICBMComponents.HELD_MODE, holderFirst ? HeldActionMode.PRIMARY : HeldActionMode.SECONDARY);
        }
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ICBMRecipes.FILL_HOLDER.get();
    }
}
