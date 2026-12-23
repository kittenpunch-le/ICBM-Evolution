package icbm.evo.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ICBMNetwork {
    private static final String VERSION = "1";

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(BlastEffectPayload.TYPE, BlastEffectPayload.CODEC, (p, c) -> icbm.evo.client.ClientHooks.showBlastEffect(p));
        registrar.playToClient(MachineStatusPayload.TYPE, MachineStatusPayload.CODEC, MachineStatusPayload::handle);
        registrar.playToServer(MachineChangePayload.TYPE, MachineChangePayload.CODEC, MachineChangePayload::handle);
        registrar.playToClient(GasPayload.TYPE, GasPayload.CODEC, (p, c) -> icbm.evo.client.ClientHooks.showGas(p));
    }

    private ICBMNetwork() {
    }
}
