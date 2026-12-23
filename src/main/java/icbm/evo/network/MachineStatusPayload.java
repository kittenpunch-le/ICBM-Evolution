package icbm.evo.network;

import icbm.evo.ICBMEvo;
import icbm.evo.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Keeps an open machine screen up to date. */
public record MachineStatusPayload(BlockPos pos, CompoundTag status) implements CustomPacketPayload {
    public static final Type<MachineStatusPayload> TYPE = new Type<>(ICBMEvo.id("machine_status"));
    public static final StreamCodec<FriendlyByteBuf, MachineStatusPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, MachineStatusPayload::pos, ByteBufCodecs.TRUSTED_COMPOUND_TAG, MachineStatusPayload::status, MachineStatusPayload::new);

    void handle(IPayloadContext context) {
        Level level = context.player().level();
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            machine.loadStatus(status, level.registryAccess());
        }
    }

    @Override
    public Type<MachineStatusPayload> type() {
        return TYPE;
    }
}
