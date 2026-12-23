package icbm.evo.client;

import icbm.evo.entity.MissileEntity;
import icbm.evo.network.BlastEffectPayload;
import icbm.evo.network.GasPayload;

/** What common code calls on the client. Nothing here may be touched on a server. */
public final class ClientHooks {
    public static void tickMissile(MissileEntity missile) {
    }

    public static void showBlastEffect(BlastEffectPayload effect) {
    }

    public static void showGas(GasPayload gas) {
    }

    private ClientHooks() {
    }
}
