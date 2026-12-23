package icbm.evo.reg;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import icbm.evo.ICBMEvo;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import javax.annotation.Nullable;

/** Block swaps that packs can change. See data/icbm_evo/data_maps/block. */
public final class ICBMDataMaps {
    public record Swap(BlockState block, float chance) {
        public static final Codec<Swap> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("block").forGetter(Swap::block),
            Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(Swap::chance)
        ).apply(i, Swap::new));
    }

    /** What nuclear fallout turns a block into. */
    public static final DataMapType<Block, Swap> RADIATION = DataMapType.builder(ICBMEvo.id("radiation_swap"), Registries.BLOCK, Swap.CODEC).build();
    /** What an EMP turns a block into. Empty unless a pack fills it. */
    public static final DataMapType<Block, Swap> EMP = DataMapType.builder(ICBMEvo.id("emp_swap"), Registries.BLOCK, Swap.CODEC).build();

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(RADIATION);
        event.register(EMP);
    }

    @Nullable
    public static Swap get(DataMapType<Block, Swap> map, BlockState state) {
        return state.getBlockHolder().getData(map);
    }

    private ICBMDataMaps() {
    }
}
