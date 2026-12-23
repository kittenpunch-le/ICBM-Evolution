package icbm.evo.entity;

import icbm.evo.ICBMConfig;
import icbm.evo.missile.FlightLogic;
import icbm.evo.missile.RadarMap;
import icbm.evo.reg.ICBMDamage;
import icbm.evo.reg.ICBMTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Hunts down other missiles. */
public class SamMissileEntity extends MissileEntity {
    private static final int MAX_TARGETS = 5;
    private static final int SCAN_DELAY = 10;

    private final Deque<Entity> targets = new ArrayDeque<>();
    @Nullable
    private Entity prey;
    private int scanTimer;
    private boolean chasing;

    public SamMissileEntity(EntityType<? extends SamMissileEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public float getMaxHealth() {
        return ICBMConfig.SAM_HEALTH.get().floatValue();
    }

    /** Gives the missile something to chase right away. */
    public void setPrey(Entity prey) {
        this.prey = prey;
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            hunt();
        }
        if (!isRemoved()) {
            super.tick();
        }
    }

    private void hunt() {
        if (prey == null || !isPrey(prey)) {
            prey = null;
            while (prey == null && !targets.isEmpty()) {
                Entity candidate = targets.poll();
                prey = isPrey(candidate) ? candidate : null;
            }
            if (prey == null && ++scanTimer >= SCAN_DELAY) {
                scanTimer = 0;
                scan();
            }
        }
        if (prey == null) {
            return;
        }
        setTarget(prey.position());
        FlightLogic logic = getFlightLogic();
        if (!chasing && logic != null && logic.canInterrupt()) {
            chasing = true;
            setFlightLogic(new FlightLogic.Follow(ICBMConfig.SAM_FUEL.get()));
        }
        if (distanceTo(prey) <= ICBMConfig.SAM_SPEED.get()) {
            prey.hurt(ICBMDamage.of(level(), ICBMDamage.MISSILE, this, getOwner()), ICBMConfig.SAM_DAMAGE.get().floatValue());
            detonate(position());
        }
    }

    private void scan() {
        double range = ICBMConfig.SAM_RANGE.get();
        List<Entity> found = new ArrayList<>(RadarMap.getNear(level(), position(), range));
        found.removeIf(e -> !isPrey(e) || Math.abs(e.getY() - getY()) > range);
        if (!ICBMConfig.SAM_RADAR_ONLY.get()) {
            found.addAll(level().getEntities(this, getBoundingBox().inflate(range), e -> e.getType().is(ICBMTags.RADAR_TARGETS) && e.isAlive()));
            found.sort((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b)));
        }
        targets.addAll(found.subList(0, Math.min(MAX_TARGETS, found.size())));
    }

    private static boolean isPrey(Entity entity) {
        return entity.isAlive() && !(entity instanceof SamMissileEntity);
    }

    /** Has no warhead, it only makes a small bang. */
    @Override
    public void detonate(Vec3 at) {
        if (!level().isClientSide && !isRemoved()) {
            ejectPassengers();
            discard();
            level().explode(this, at.x, at.y, at.z, 1, Level.ExplosionInteraction.NONE);
        }
    }
}
