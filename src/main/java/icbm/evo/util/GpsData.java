package icbm.evo.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Optional;

/** Coordinates stored on a tool, or on an explosive that needs a destination. */
public record GpsData(Vec3 pos, Optional<ResourceKey<Level>> dimension) {
    public static final Codec<GpsData> CODEC = RecordCodecBuilder.create(i -> i.group(
        Vec3.CODEC.fieldOf("pos").forGetter(GpsData::pos),
        Level.RESOURCE_KEY_CODEC.optionalFieldOf("dimension").forGetter(GpsData::dimension)
    ).apply(i, GpsData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, GpsData> STREAM_CODEC = StreamCodec.composite(
        VecCodecs.VEC3, GpsData::pos,
        ByteBufCodecs.optional(ResourceKey.streamCodec(Registries.DIMENSION)), GpsData::dimension,
        GpsData::new);

    public static GpsData of(Level level, Vec3 pos) {
        return new GpsData(pos, Optional.of(level.dimension()));
    }

    public boolean isIn(Level level) {
        return dimension.isEmpty() || dimension.get() == level.dimension();
    }

    public Component describe() {
        String x = format(pos.x), y = format(pos.y), z = format(pos.z);
        return dimension.isPresent()
            ? Component.translatable("info.icbm_evo.gps.target_world", x, y, z, dimension.get().location().toString())
            : Component.translatable("info.icbm_evo.gps.target", x, y, z);
    }

    public static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
