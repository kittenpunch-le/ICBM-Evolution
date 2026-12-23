package icbm.evo.compat;

import icbm.evo.ICBMEvo;
import icbm.evo.reg.ICBMItems;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * The mod brings its own steel, plates, wires and circuits. Where another mod has them too, those are used and ours are hidden.
 * Recipes take either. Which ones can still be crafted is up to the conditions in the recipe files, see NoOtherSource.
 */
public final class Materials {
    /** Whose materials to use if there are many. The same order as in All the Mods 10. */
    private static final List<String> PREFERRED = List.of("minecraft", "alltheores", "mekanism", "immersiveengineering");

    /** True if another mod has the same material, such as another item in c:ingots/steel. */
    public static boolean isDuplicate(ItemLike material) {
        // Steel clumps are only good for making steel
        return getOthers(material.asItem() == ICBMItems.get("clump_steel") ? ICBMItems.get("ingot_steel") : material).findAny().isPresent();
    }

    /** The same amount of the other mod's material, or the stack itself if there is none. */
    public static ItemStack replace(ItemStack stack) {
        return getOthers(stack.getItem())
            .min(Comparator.<Holder<Item>>comparingInt(item -> {
                int index = PREFERRED.indexOf(getNamespace(item));
                return index < 0 ? PREFERRED.size() : index;
            }).thenComparing(Holder::getRegisteredName))
            .map(item -> new ItemStack(item, stack.getCount())).orElse(stack);
    }

    /** Looks only at tags of one material, such as c:ingots/steel and not c:ingots. */
    private static Stream<Holder<Item>> getOthers(ItemLike material) {
        return material.asItem().builtInRegistryHolder().tags()
            .filter(tag -> tag.location().getNamespace().equals("c") && tag.location().getPath().contains("/"))
            .<Holder<Item>>flatMap(tag -> BuiltInRegistries.ITEM.getTag(tag).stream().flatMap(found -> found.stream()))
            .filter(Materials::isForeign);
    }

    public static boolean isForeign(Holder<Item> item) {
        return !getNamespace(item).equals(ICBMEvo.MOD_ID);
    }

    private static String getNamespace(Holder<Item> item) {
        return item.unwrapKey().map(key -> key.location().getNamespace()).orElse("");
    }

    public static List<ItemStack> getDuplicates() {
        return ICBMItems.MATERIALS.stream().filter(Materials::isDuplicate).map(material -> new ItemStack(material.asItem())).toList();
    }

    private Materials() {
    }
}
