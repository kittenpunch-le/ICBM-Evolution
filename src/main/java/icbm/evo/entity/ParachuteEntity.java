package icbm.evo.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;

/** Falls slowly. The parachute can be picked up where it lands. */
public class ParachuteEntity extends CargoEntity {
    public ParachuteEntity(EntityType<? extends ParachuteEntity> type, Level level) {
        super(type, level);
    }

    public float getRenderScale() {
        return getFirstPassenger() == null || getFirstPassenger() instanceof ItemEntity ? 1 : 2;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.01;
    }

    @Override
    protected float getDrag() {
        return 0.95F;
    }

    @Override
    protected void release() {
        super.release();
        if (!level().isClientSide && dropsItem()) {
            spawnAtLocation(getStack().copy());
        }
    }
}
