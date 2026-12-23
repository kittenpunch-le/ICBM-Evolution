package icbm.evo.crafting;

import icbm.evo.ICBMEvo;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Recipes that move items in and out of missiles and cargo holders. */
public final class ICBMRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ICBMEvo.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FillHolderRecipe>> FILL_HOLDER = simple("fill_holder", FillHolderRecipe::new);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<EmptyHolderRecipe>> EMPTY_HOLDER = simple("empty_holder", EmptyHolderRecipe::new);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FillClusterRecipe>> FILL_CLUSTER = simple("fill_cluster", FillClusterRecipe::new);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CopyGpsRecipe>> COPY_GPS = simple("copy_gps", CopyGpsRecipe::new);

    private static <T extends CraftingRecipe> DeferredHolder<RecipeSerializer<?>, RecipeSerializer<T>> simple(String name, SimpleCraftingRecipeSerializer.Factory<T> factory) {
        return SERIALIZERS.register(name, () -> new SimpleCraftingRecipeSerializer<>(factory));
    }

    private ICBMRecipes() {
    }
}
