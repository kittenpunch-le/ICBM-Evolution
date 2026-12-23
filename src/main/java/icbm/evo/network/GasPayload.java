package icbm.evo.network;

import icbm.evo.ICBMEvo;
import icbm.evo.util.VecCodecs;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Blocks that gas has just spread to.
 *
 * @param color RGB, or -1 for a random one per puff
 * @param life  ticks until the gas is gone
 */
public record GasPayload(List<Long> blocks, int color, int life) implements CustomPacketPayload {
    private static final double RANGE = 128;
    /** Keeps packets well below the size limit. */
    private static final int MAX_BLOCKS = 4096;

    public static final Type<GasPayload> TYPE = new Type<>(ICBMEvo.id("gas"));
    public static final StreamCodec<ByteBuf, GasPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.<ByteBuf, Long>list(MAX_BLOCKS).apply(new StreamCodec<>() {
            @Override
            public Long decode(ByteBuf buffer) {
                return buffer.readLong();
            }

            @Override
            public void encode(ByteBuf buffer, Long value) {
                buffer.writeLong(value);
            }
        }), GasPayload::blocks,
        ByteBufCodecs.INT, GasPayload::color,
        ByteBufCodecs.VAR_INT, GasPayload::life,
        GasPayload::new);

    public static void send(ServerLevel level, Vec3 pos, LongArrayList blocks, int color, int life) {
        for (int from = 0; from < blocks.size(); from += MAX_BLOCKS) {
            LongList part = new LongArrayList(blocks.subList(from, Math.min(blocks.size(), from + MAX_BLOCKS)));
            PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, RANGE, new GasPayload(part, color, life));
        }
    }

    @Override
    public Type<GasPayload> type() {
        return TYPE;
    }
}
