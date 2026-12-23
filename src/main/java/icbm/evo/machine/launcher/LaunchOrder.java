package icbm.evo.machine.launcher;

import icbm.evo.entity.MissileEntity;
import icbm.evo.entity.SamMissileEntity;
import icbm.evo.radio.RadioMessage;
import icbm.evo.util.VecCodecs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * What to shoot at.
 *
 * @param target    place to hit
 * @param launchers how many launchers fire at once. More make each less accurate
 * @param cause     who pressed the button
 * @param prey      missile that a surface to air missile should go after
 */
public record LaunchOrder(@Nullable Vec3 target, int launchers, @Nullable Entity cause, @Nullable MissileEntity prey) {
    public static LaunchOrder at(@Nullable Vec3 target, @Nullable Entity cause) {
        return new LaunchOrder(target, 1, cause, null);
    }

    static LaunchOrder from(RadioMessage message, @Nullable Vec3 target, int launchers) {
        return new LaunchOrder(target, launchers, message.cause(), message.incoming());
    }

    void brief(MissileEntity missile) {
        missile.setOwner(cause);
        if (prey != null && missile instanceof SamMissileEntity sam) {
            sam.setPrey(prey);
        }
    }

    /** People and prey may be gone after a restart, so only the target is kept. */
    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        VecCodecs.put(tag, "target", target);
        tag.putInt("launchers", launchers);
        return tag;
    }

    static LaunchOrder load(CompoundTag tag) {
        return new LaunchOrder(VecCodecs.get(tag, "target"), Math.max(1, tag.getInt("launchers")), null, null);
    }
}
