package icbm.evo.crafting;

import icbm.evo.item.HeldContents;
import icbm.evo.reg.ICBMComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Takes the item back out of an item holder missile, parachute or balloon. */
public class EmptyHolderRecipe extends CustomRecipe {
    public EmptyHolderRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static ItemStack findHolder(CraftingInput input) {
        if (input.ingredientCount() == 1) {
            for (ItemStack stack : input.items()) {
                // The empty holder is left in the slot, so there can only be one
                if (stack.getCount() == 1 && FillHolderRecipe.isHolder(stack) && !HeldContents.get(stack).isEmpty()) {
                    return stack;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !findHolder(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return HeldContents.get(findHolder(input));
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int slot = 0; slot < input.size(); slot++) {
            if (!input.getItem(slot).isEmpty()) {
                ItemStack holder = input.getItem(slot).copyWithCount(1);
                HeldContents.set(holder, ItemStack.EMPTY);
                holder.remove(ICBMComponents.HELD_MODE);
                left.set(slot, holder);
            }
        }
        return left;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ICBMRecipes.EMPTY_HOLDER.get();
    }
}
