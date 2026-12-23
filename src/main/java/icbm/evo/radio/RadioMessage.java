package icbm.evo.radio;

import icbm.evo.entity.MissileEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * Something sent over a radio channel.
 *
 * @param target   place to aim at
 * @param incoming missile that a radar wants shot down
 * @param trigger  whether devices should fire
 * @param cause    who sent it
 * @param reply    where devices report back
 */
public record RadioMessage(String channel, @Nullable Vec3 target, @Nullable MissileEntity incoming, boolean trigger,
                           @Nullable Entity cause, Consumer<Component> reply) {
    public static RadioMessage trigger(String channel, @Nullable Entity cause, Consumer<Component> reply) {
        return new RadioMessage(channel, null, null, true, cause, reply);
    }

    public static RadioMessage triggerAt(String channel, Vec3 target, @Nullable Entity cause, Consumer<Component> reply) {
        return new RadioMessage(channel, target, null, true, cause, reply);
    }

    public static RadioMessage incoming(String channel, MissileEntity missile) {
        return new RadioMessage(channel, missile.position(), missile, true, null, c -> {
        });
    }
}
