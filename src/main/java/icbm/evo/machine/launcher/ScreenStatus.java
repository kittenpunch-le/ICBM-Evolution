package icbm.evo.machine.launcher;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

/** What the launch button on a screen says and whether it can be pressed. */
public record ScreenStatus(Component text, boolean ready) {
    public static final ScreenStatus UNKNOWN = new ScreenStatus(CommonComponents.EMPTY, false);

    public static ScreenStatus of(LaunchStatus status) {
        return new ScreenStatus(status.message(), !status.blocking());
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        ComponentSerialization.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), text).ifSuccess(t -> tag.put("status_text", t));
        tag.putBoolean("status_ready", ready);
    }

    public static ScreenStatus load(CompoundTag tag, HolderLookup.Provider registries) {
        return new ScreenStatus(ComponentSerialization.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("status_text"))
            .result().orElse(CommonComponents.EMPTY), tag.getBoolean("status_ready"));
    }

    /** Machines with a launch button. */
    public interface Holder {
        ScreenStatus getScreenStatus();
    }

    /** Machines that can be given a target. */
    public interface Targeted {
        net.minecraft.world.phys.Vec3 getTarget();
    }
}
