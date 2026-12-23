package icbm.evo.crafting;

import com.mojang.serialization.MapCodec;
import icbm.evo.compat.Materials;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.conditions.ICondition;

/** Loads a recipe only if no other mod has an item with that tag, so that nobody ends up with two kinds of steel. */
public record NoOtherSource(TagKey<Item> tag) implements ICondition {
    public static final MapCodec<NoOtherSource> CODEC = TagKey.codec(Registries.ITEM).fieldOf("tag").xmap(NoOtherSource::new, NoOtherSource::tag);

    @Override
    public boolean test(IContext context) {
        return context.getTag(tag).stream().noneMatch(Materials::isForeign);
    }

    @Override
    public MapCodec<NoOtherSource> codec() {
        return CODEC;
    }
}
