package icbm.evo.explosive;

import icbm.evo.util.GpsData;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Where a blast goes off and what set it off.
 *
 * @param source    entity that exploded, such as a missile
 * @param owner     whoever is to blame for it
 * @param direction way the explosive points. Only breaching uses it
 * @param target    destination. Only ender uses it
 */
public record BlastContext(ServerLevel level, Vec3 pos, @Nullable Entity source, @Nullable Entity owner, float scale,
                           @Nullable Direction direction, @Nullable GpsData target) {
    public static BlastContext at(ServerLevel level, Vec3 pos) {
        return new BlastContext(level, pos, null, null, 1, null, null);
    }

    public BlastContext from(@Nullable Entity source, @Nullable Entity owner) {
        return new BlastContext(level, pos, source, owner, scale, direction, target);
    }

    public BlastContext scaled(float scale) {
        return new BlastContext(level, pos, source, owner, scale, direction, target);
    }

    public BlastContext facing(@Nullable Direction direction) {
        return new BlastContext(level, pos, source, owner, scale, direction, target);
    }

    public BlastContext targeting(@Nullable GpsData target) {
        return new BlastContext(level, pos, source, owner, scale, direction, target);
    }
}
