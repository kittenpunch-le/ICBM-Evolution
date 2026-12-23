package icbm.evo.missile;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** How an item holder missile uses its item when it hits something. */
public enum HeldActionMode implements StringRepresentable {
    PRIMARY("primary"), SECONDARY("secondary"), PRIMARY_FIRST("primary_first"), SECONDARY_FIRST("secondary_first");

    public static final Codec<HeldActionMode> CODEC = StringRepresentable.fromEnum(HeldActionMode::values);
    public static final StreamCodec<ByteBuf, HeldActionMode> STREAM_CODEC =
        ByteBufCodecs.idMapper(ByIdMap.continuous(HeldActionMode::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP), HeldActionMode::ordinal);

    private final String name;

    HeldActionMode(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public boolean startsWithPrimary() {
        return this == PRIMARY || this == PRIMARY_FIRST;
    }

    public boolean triesBoth() {
        return this == PRIMARY_FIRST || this == SECONDARY_FIRST;
    }
}
