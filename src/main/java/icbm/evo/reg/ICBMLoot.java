package icbm.evo.reg;

import com.mojang.serialization.MapCodec;
import icbm.evo.ICBMEvo;
import icbm.evo.compat.PackMaterialFunction;
import icbm.evo.crafting.NoOtherSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What the data files of the mod need to work with the materials of other mods. */
public final class ICBMLoot {
    public static final DeferredRegister<LootItemFunctionType<?>> FUNCTIONS = DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, ICBMEvo.MOD_ID);
    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS = DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, ICBMEvo.MOD_ID);

    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<PackMaterialFunction>> PACK_MATERIAL =
        FUNCTIONS.register("pack_material", () -> new LootItemFunctionType<>(PackMaterialFunction.CODEC));

    static {
        CONDITIONS.register("no_other_source", () -> NoOtherSource.CODEC);
    }

    private ICBMLoot() {
    }
}
