package icbm.evo.content.entity;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import icbm.evo.reg.ICBMItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Surface-to-air missile — the 1.21.1 port of icbm.classic's EntitySurfaceToAirMissile.
 * Acquires the nearest hostile monster, homes in on it (HOMING flight), and detonates on
 * proximity. Falls back to a straight ballistic trajectory when no target is available.
 */
public class EntitySurfaceToAirMissile extends EntityMissileActionable
{
    private static final int ACQUIRE_RANGE = 48;
    private static final double PROXIMITY_SQR = 6.25D; // 2.5 blocks

    @Nullable
    private UUID samTarget;

    public EntitySurfaceToAirMissile(EntityType<? extends ThrowableProjectile> type, Level level)
    {
        super(type, level);
    }

    public EntitySurfaceToAirMissile(EntityType<? extends ThrowableProjectile> type, LivingEntity shooter, Level level)
    {
        super(type, shooter, level);
    }

    @Override
    public void tick()
    {
        if (!level().isClientSide() && level() instanceof ServerLevel serverLevel)
        {
            Entity target = samTarget != null ? serverLevel.getEntity(samTarget) : null;
            boolean targetValid = target != null && target.isAlive() && target instanceof Monster
                    && target.distanceToSqr(this) <= (double) ACQUIRE_RANGE * ACQUIRE_RANGE;

            if (!targetValid)
            {
                samTarget = findNearestMonster();
            }

            if (samTarget != null)
            {
                setTargetEntity(samTarget);
                setFlightMode(FlightMode.HOMING);
                Entity locked = serverLevel.getEntity(samTarget);
                if (locked != null && locked.distanceToSqr(this) <= PROXIMITY_SQR)
                {
                    detonate();
                    return;
                }
            }
        }
        super.tick();
    }

    @Nullable
    private UUID findNearestMonster()
    {
        double r = ACQUIRE_RANGE;
        AABB area = new AABB(getX() - r, getY() - r, getZ() - r, getX() + r, getY() + r, getZ() + r);
        List<Monster> monsters = level().getEntitiesOfClass(Monster.class, area, Monster::isAlive);
        Monster nearest = null;
        double best = Double.MAX_VALUE;
        for (Monster m : monsters)
        {
            double d = m.distanceToSqr(this);
            if (d < best)
            {
                best = d;
                nearest = m;
            }
        }
        return nearest != null ? nearest.getUUID() : null;
    }

    @Override
    public ItemStack getItem()
    {
        return ICBMItems.SURFACE_TO_AIR_MISSILE.get().getDefaultInstance();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (samTarget != null)
        {
            tag.putUUID("SAMTarget", samTarget);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("SAMTarget"))
        {
            samTarget = tag.getUUID("SAMTarget");
        }
    }
}