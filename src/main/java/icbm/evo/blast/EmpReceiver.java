package icbm.evo.blast;

import net.minecraft.world.phys.Vec3;

/** A block entity or entity that decides for itself what an EMP does to it. */
public interface EmpReceiver {
    void onEmp(BlastEmp emp, Vec3 at);

    /** Whether the items inside are hit as well. */
    default boolean empReachesItems() {
        return true;
    }
}
