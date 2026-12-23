package icbm.evo.reg;

import com.mojang.serialization.Codec;
import icbm.evo.ICBMEvo;
import icbm.evo.missile.HeldActionMode;
import icbm.evo.util.GpsData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ICBMComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ICBMEvo.MOD_ID);

    /** Coordinates saved by a tool or an ender explosive. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GpsData>> GPS =
        COMPONENTS.registerComponentType("gps", b -> b.persistent(GpsData.CODEC).networkSynchronized(GpsData.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> RADIO_CHANNEL =
        COMPONENTS.registerComponentType("radio_channel", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGY =
        COMPONENTS.registerComponentType("energy", b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Item carried by an item holder missile, a parachute or a balloon. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> HELD_ITEM =
        COMPONENTS.registerComponentType("held_item", b -> b.persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HeldActionMode>> HELD_MODE =
        COMPONENTS.registerComponentType("held_mode", b -> b.persistent(HeldActionMode.CODEC).networkSynchronized(HeldActionMode.STREAM_CODEC));
    /** What a cluster missile drops. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> CLUSTER =
        COMPONENTS.registerComponentType("cluster", b -> b.persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC));

    private ICBMComponents() {
    }
}
