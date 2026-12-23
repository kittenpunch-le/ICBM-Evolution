package icbm.evo.compat;

import icbm.evo.ICBMConfig;
import icbm.evo.ICBMEvo;
import icbm.evo.crafting.FillHolderRecipe;
import icbm.evo.item.HeldContents;
import icbm.evo.missile.ClusterContents;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.reg.ICBMItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Tells JEI about the contents of missiles, parachutes and balloons. Only loaded when JEI is there. */
@JeiPlugin
public class JeiSupport implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ICBMEvo.id("jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        for (Item holder : holders()) {
            registration.registerSubtypeInterpreter(holder, new Contents(registration, HeldContents::get));
        }
        // The charge
        registration.registerSubtypeInterpreter(ICBMItems.BATTERY.get(), new ISubtypeInterpreter<>() {
            @Override
            @Nullable
            public Object getSubtypeData(ItemStack battery, UidContext context) {
                return battery.get(ICBMComponents.ENERGY);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack battery, UidContext context) {
                return String.valueOf(battery.getOrDefault(ICBMComponents.ENERGY, 0));
            }
        });
        // The first item stands for all
        registration.registerSubtypeInterpreter(ICBMItems.CLUSTER_MISSILE.get(), new Contents(registration, cluster -> ClusterContents.get(cluster).stream().findFirst().orElse(ItemStack.EMPTY)));
    }

    private static List<Item> holders() {
        return List.of(ICBMItems.PARACHUTE.get(), ICBMItems.BALLOON.get(), ICBMItems.HELD_ITEM_MISSILE.get());
    }

    private record Contents(ISubtypeRegistration registration, Function<ItemStack, ItemStack> getter) implements ISubtypeInterpreter<ItemStack> {
        @Override
        @Nullable
        public Object getSubtypeData(ItemStack holder, UidContext context) {
            ItemStack held = getter.apply(holder);
            return held.isEmpty() ? null : new Key(held);
        }

        @Override
        public String getLegacyStringSubtypeInfo(ItemStack holder, UidContext context) {
            ItemStack held = getter.apply(holder);
            return held.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        }
    }

    /** Item stacks have no equals of their own. */
    private record Key(ItemStack stack) {
        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && ItemStack.isSameItemSameComponents(stack, key.stack);
        }

        @Override
        public int hashCode() {
            return ItemStack.hashItemAndComponents(stack);
        }
    }

    /** The recipes are special ones without a fixed result, so every item gets an example. */
    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!ICBMConfig.JEI_PAYLOADS.get()) {
            return;
        }
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        for (ItemStack item : registration.getIngredientManager().getAllItemStacks()) {
            for (Item type : holders()) {
                ItemStack empty = new ItemStack(type);
                if (item.is(type) || !FillHolderRecipe.accepts(empty, item)) {
                    continue;
                }
                ItemStack filled = empty.copy();
                HeldContents.set(filled, item);
                add(recipes, "fill", filled, Ingredient.of(empty), exactly(item));
                add(recipes, "empty", item.copyWithCount(1), exactly(filled));
            }
            if (ClusterContents.isAllowed(item) && ClusterContents.fits(List.of(item))) {
                ItemStack filled = ICBMItems.CLUSTER_MISSILE.toStack();
                ClusterContents.set(filled, List.of(item.copyWithCount(1)));
                add(recipes, "cluster", filled, Ingredient.of(ICBMItems.CLUSTER_MISSILE), exactly(item));
            }
        }
        registration.addRecipes(RecipeTypes.CRAFTING, recipes);
    }

    private static Ingredient exactly(ItemStack stack) {
        return stack.isComponentsPatchEmpty() ? Ingredient.of(stack) : DataComponentIngredient.of(false, stack);
    }

    private static void add(List<RecipeHolder<CraftingRecipe>> recipes, String kind, ItemStack result, Ingredient... ingredients) {
        recipes.add(new RecipeHolder<>(ICBMEvo.id("jei/" + kind + "/" + recipes.size()),
            new ShapelessRecipe("", CraftingBookCategory.MISC, result, NonNullList.of(Ingredient.EMPTY, ingredients))));
    }
}
