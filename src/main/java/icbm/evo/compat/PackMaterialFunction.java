package icbm.evo.compat;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import icbm.evo.reg.ICBMLoot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;

/** Drops the steel, sulfur and so on of another mod if there is one. */
public class PackMaterialFunction extends LootItemConditionalFunction {
    public static final MapCodec<PackMaterialFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, PackMaterialFunction::new));

    private PackMaterialFunction(List<LootItemCondition> conditions) {
        super(conditions);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return Materials.replace(stack);
    }

    @Override
    public LootItemFunctionType<PackMaterialFunction> getType() {
        return ICBMLoot.PACK_MATERIAL.get();
    }
}
