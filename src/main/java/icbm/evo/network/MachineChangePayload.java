package icbm.evo.network;

import icbm.evo.ICBMEvo;
import icbm.evo.machine.MachineMenu;
import icbm.evo.machine.Setting;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A player changed something on a machine screen. */
public record MachineChangePayload(int menu, Setting setting, String value) implements CustomPacketPayload {
    public static final Type<MachineChangePayload> TYPE = new Type<>(ICBMEvo.id("machine_change"));
    public static final StreamCodec<ByteBuf, MachineChangePayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, MachineChangePayload::menu,
        ByteBufCodecs.idMapper(i -> Setting.values()[Math.floorMod(i, Setting.values().length)], Setting::ordinal), MachineChangePayload::setting,
        ByteBufCodecs.stringUtf8(Setting.MAX_LENGTH), MachineChangePayload::value,
        MachineChangePayload::new);

    void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator()
            && player.containerMenu instanceof MachineMenu open && open.containerId == menu && open.stillValid(player)) {
            open.getMachine().change(setting, value, player);
        }
    }

    @Override
    public Type<MachineChangePayload> type() {
        return TYPE;
    }
}
