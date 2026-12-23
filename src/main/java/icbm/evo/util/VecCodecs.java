package icbm.evo.util;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public final class VecCodecs {
    public static final StreamCodec<ByteBuf, Vec3> VEC3 = StreamCodec.composite(
        ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);

    public static void put(CompoundTag tag, String key, @Nullable Vec3 vec) {
        if (vec != null) {
            CompoundTag sub = new CompoundTag();
            sub.putDouble("x", vec.x);
            sub.putDouble("y", vec.y);
            sub.putDouble("z", vec.z);
            tag.put(key, sub);
        }
    }

    @Nullable
    public static Vec3 get(CompoundTag tag, String key) {
        if (!tag.contains(key, CompoundTag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag sub = tag.getCompound(key);
        return new Vec3(sub.getDouble("x"), sub.getDouble("y"), sub.getDouble("z"));
    }

    private VecCodecs() {
    }
}
