package icbm.evo.network;

import icbm.evo.ICBMEvo;
import icbm.evo.util.VecCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tells clients to draw the particles of a blast. */
public record BlastEffectPayload(Kind kind, Vec3 pos, float radius) implements CustomPacketPayload {
    public enum Kind {MUSHROOM_CLOUD, EMP, ENDER}

    private static final double RANGE = 512;

    public static final Type<BlastEffectPayload> TYPE = new Type<>(ICBMEvo.id("blast_effect"));
    public static final StreamCodec<ByteBuf, BlastEffectPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.idMapper(i -> Kind.values()[Math.floorMod(i, Kind.values().length)], Kind::ordinal), BlastEffectPayload::kind,
        VecCodecs.VEC3, BlastEffectPayload::pos,
        ByteBufCodecs.FLOAT, BlastEffectPayload::radius,
        BlastEffectPayload::new);

    public static void send(ServerLevel level, Kind kind, Vec3 pos, float radius) {
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, RANGE, new BlastEffectPayload(kind, pos, radius));
    }

    @Override
    public Type<BlastEffectPayload> type() {
        return TYPE;
    }
}
