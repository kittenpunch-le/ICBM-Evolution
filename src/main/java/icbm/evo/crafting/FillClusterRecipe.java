package icbm.evo.crafting;

import icbm.evo.item.ClusterMissileItem;
import icbm.evo.missile.ClusterContents;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Adds one of each other item in the grid to a cluster missile, as long as there is room. */
public class FillClusterRecipe extends CustomRecipe {
    public FillClusterRecipe(CraftingBookCategory category) {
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
        ItemStack cluster = ItemStack.EMPTY;
        List<ItemStack> added = new ArrayList<>();
        for (ItemStack stack : input.items()) {
            if (stack.getItem() instanceof ClusterMissileItem) {
                if (!cluster.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                cluster = stack.copyWithCount(1);
            } else if (!stack.isEmpty()) {
                if (!ClusterContents.isAllowed(stack)) {
                    return ItemStack.EMPTY;
                }
                added.add(stack.copyWithCount(1));
            }
        }
        if (cluster.isEmpty() || added.isEmpty()) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> all = new ArrayList<>(ClusterContents.get(cluster));
        all.addAll(added);
        if (!ClusterContents.fits(all)) {
            return ItemStack.EMPTY;
        }
        ClusterContents.set(cluster, all);
        return cluster;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ICBMRecipes.FILL_CLUSTER.get();
    }
}
