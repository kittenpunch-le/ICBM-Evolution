package icbm.evo.entity;

import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.ExplosiveItem;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A missile that carries one of the mod's explosives. */
public class ExplosiveMissileEntity extends MissileEntity {
    public ExplosiveMissileEntity(EntityType<? extends ExplosiveMissileEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public float getMaxHealth() {
        return healthOf(ExplosiveItem.of(getStack()));
    }

    @Override
    public void detonate(Vec3 at) {
        if (level() instanceof ServerLevel level && !isRemoved()) {
            ejectPassengers();
            Vec3 heading = getHeading();
            discard();
            ExplosiveItem.detonate(getStack(), BlastContext.at(level, at).from(this, getOwner())
                .facing(Direction.getNearest(heading.x, heading.y, heading.z)));
        }
    }
}
