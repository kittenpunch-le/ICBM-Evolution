package icbm.evo.gametest;

import icbm.evo.ICBMEvo;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Opens JEI pages for {@link ClientShots}. */
@JeiPlugin
public class JeiShots implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return ICBMEvo.id("shots");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        JeiShots.runtime = runtime;
    }

    static void open(ItemStack stack, boolean uses) {
        runtime.getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory()
            .createFocus(uses ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack));
    }
}
