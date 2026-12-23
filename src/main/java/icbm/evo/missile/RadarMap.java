package icbm.evo.missile;

import icbm.evo.entity.MissileEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Every missile currently in a level, so radars do not have to search the world for them. */
public final class RadarMap {
    private static final Map<Level, Set<MissileEntity>> MISSILES = new WeakHashMap<>();

    public static void add(MissileEntity missile) {
        MISSILES.computeIfAbsent(missile.level(), l -> Collections.newSetFromMap(new WeakHashMap<>())).add(missile);
    }

    public static void remove(MissileEntity missile) {
        Set<MissileEntity> missiles = MISSILES.get(missile.level());
        if (missiles != null) {
            missiles.remove(missile);
        }
    }

    /** Missiles within a flat distance, nearest first. */
    public static List<MissileEntity> getNear(Level level, Vec3 center, double range) {
        List<MissileEntity> found = new ArrayList<>();
        for (MissileEntity missile : MISSILES.getOrDefault(level, Set.of())) {
            if (missile.isAlive() && missile.position().subtract(center).horizontalDistanceSqr() <= range * range) {
                found.add(missile);
            }
        }
        found.sort((a, b) -> Double.compare(a.distanceToSqr(center), b.distanceToSqr(center)));
        return found;
    }

    private RadarMap() {
    }
}
