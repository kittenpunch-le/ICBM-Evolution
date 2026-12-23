package icbm.evo.content.entity;

import java.util.UUID;

import javax.annotation.Nullable;

import icbm.evo.blast.ExplosionEngine;
import icbm.evo.blast.WarheadType;
import icbm.evo.reg.ICBMItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Generic configurable missile — the 1.21.1 port of icbm.classic's EntityMissileActionable.
 *
 * <p>Carries a {@link WarheadType}, a blast size, and a flight mode. Powered modes steer
 * the missile each tick (DIRECT flies along its look vector, HOMING curves toward a target);
 * when fuel runs out the missile becomes ballistic. Any impact detonates the warhead via
 * {@link ExplosionEngine}.</p>
 */
public class EntityMissileActionable extends ThrowableProjectile implements ItemSupplier
{
    /** Flight behaviour. */
    public enum FlightMode
    {
        DIRECT, HOMING, DEAD;

        public static FlightMode byName(String name)
        {
            for (FlightMode mode : values())
            {
                if (mode.name().equalsIgnoreCase(name))
                {
                    return mode;
                }
            }
            return DIRECT;
        }
    }

    private static final String TAG_WARHEAD = "Warhead";
    private static final String TAG_SIZE = "BlastSize";
    private static final String TAG_MODE = "FlightMode";
    private static final String TAG_FUEL = "Fuel";
    private static final String TAG_FUSE = "Fuse";
    private static final String TAG_SPEED = "Speed";
    private static final String TAG_TARGET_POS = "TargetPos";
    private static final String TAG_TARGET_ID = "TargetId";

    private WarheadType warhead = WarheadType.CONDENSED;
    private float blastSize = 1.0F;
    private FlightMode flightMode = FlightMode.DIRECT;
    private int fuel = 100;
    private int fuse = -1;
    private double speed = 1.2D;
    @Nullable
    private Vec3 targetPos;
    @Nullable
    private UUID targetId;
    private boolean impacted;

    public EntityMissileActionable(EntityType<? extends ThrowableProjectile> type, Level level)
    {
        super(type, level);
    }

    public EntityMissileActionable(EntityType<? extends ThrowableProjectile> type, LivingEntity shooter, Level level)
    {
        super(type, shooter.getX(), shooter.getEyeY() - 0.1D, shooter.getZ(), level);
        setOwner(shooter);
    }

    public EntityMissileActionable(EntityType<? extends ThrowableProjectile> type, double x, double y, double z, Level level)
    {
        super(type, x, y, z, level);
    }

    // ---- configuration (used by items and, later, launchers) ----

    public void setWarhead(WarheadType warhead)
    {
        this.warhead = warhead;
    }

    public WarheadType getWarhead()
    {
        return warhead;
    }

    public void setBlastSize(float size)
    {
        this.blastSize = size;
    }

    public float getBlastSize()
    {
        return blastSize;
    }

    public void setFlightMode(FlightMode mode)
    {
        this.flightMode = mode;
    }

    public FlightMode getFlightMode()
    {
        return flightMode;
    }

    public void setFuel(int fuel)
    {
        this.fuel = fuel;
    }

    public void setFuse(int fuse)
    {
        this.fuse = fuse;
    }

    public void setSpeed(double speed)
    {
        this.speed = speed;
    }

    /** Rendered as the cluster missile item by default; subclasses override for their own item. */
    @Override
    public ItemStack getItem()
    {
        return ICBMItems.CLUSTER_MISSILE.get().getDefaultInstance();
    }

    public void setTarget(@Nullable Vec3 target)
    {
        this.targetPos = target;
        this.targetId = null;
    }

    public void setTargetEntity(@Nullable UUID id)
    {
        this.targetId = id;
        this.targetPos = null;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder)
    {
        // no client-critical synced data in this phase; the renderer keys off the entity type
    }

    // ---- missiles do not fall under gravity while powered; gravity is applied manually in DEAD mode ----

    @Override
    protected double getDefaultGravity()
    {
        return 0.0D;
    }

    @Override
    public boolean canHitEntity(Entity entity)
    {
        return entity != getOwner() && entity instanceof LivingEntity;
    }

    @Override
    public void tick()
    {
        if (level().isClientSide())
        {
            super.tick();
            return;
        }

        // timed fuse
        if (fuse > 0 && --fuse == 0)
        {
            detonate();
            return;
        }

        // fuel / flight mode
        if (flightMode != FlightMode.DEAD)
        {
            if (fuel > 0)
            {
                fuel--;
                applyFlight();
            }
            else
            {
                flightMode = FlightMode.DEAD;
            }
        }

        if (flightMode == FlightMode.DEAD)
        {
            // ballistic: gravity + drag, collision handled by the vanilla projectile tick
            Vec3 motion = getDeltaMovement().add(0.0D, -0.03D, 0.0D).scale(0.99D);
            setDeltaMovement(motion);
            super.tick();
        }
        else
        {
            // powered flight: move along delta movement, check impact manually
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS)
            {
                hitTargetOrDeflectSelf(hit);
                return;
            }
            Vec3 motion = getDeltaMovement();
            setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
            updateRotation();
            setDeltaMovement(motion.scale(0.99D));
        }
    }

    private void applyFlight()
    {
        switch (flightMode)
        {
            case DIRECT -> setDeltaMovement(getLookAngle().scale(speed));
            case HOMING -> {
                Vec3 target = resolveTarget();
                if (target != null)
                {
                    Vec3 desired = target.subtract(position()).normalize().scale(speed);
                    setDeltaMovement(getDeltaMovement().add(desired.subtract(getDeltaMovement()).scale(0.3D)));
                }
                else
                {
                    setDeltaMovement(getLookAngle().scale(speed));
                }
            }
            default -> { }
        }
    }

    @Nullable
    private Vec3 resolveTarget()
    {
        if (targetId != null)
        {
            Entity target = level() instanceof ServerLevel serverLevel ? serverLevel.getEntity(targetId) : null;
            if (target != null && target.isAlive())
            {
                return target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            }
            targetId = null;
        }
        return targetPos;
    }

    @Override
    protected void onHitBlock(BlockHitResult result)
    {
        detonate();
    }

    @Override
    protected void onHitEntity(EntityHitResult result)
    {
        detonate();
    }

    /** Detonates the warhead and removes the missile. Server-side only. */
    public void detonate()
    {
        if (impacted || level().isClientSide())
        {
            return;
        }
        impacted = true;
        if (level() instanceof ServerLevel server)
        {
            onDetonate(server);
            Entity source = getOwner() != null ? getOwner() : this;
            ExplosionEngine.detonate(server, source, position(), warhead, blastSize);
        }
        discard();
    }

    /** Hook for subclasses to react to detonation (e.g. drop a carried item). Server-side only. */
    protected void onDetonate(ServerLevel level)
    {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        tag.putString(TAG_WARHEAD, warhead.getRegistryName());
        tag.putFloat(TAG_SIZE, blastSize);
        tag.putString(TAG_MODE, flightMode.name());
        tag.putInt(TAG_FUEL, fuel);
        tag.putInt(TAG_FUSE, fuse);
        tag.putDouble(TAG_SPEED, speed);
        if (targetPos != null)
        {
            tag.putDouble(TAG_TARGET_POS + "X", targetPos.x);
            tag.putDouble(TAG_TARGET_POS + "Y", targetPos.y);
            tag.putDouble(TAG_TARGET_POS + "Z", targetPos.z);
        }
        if (targetId != null)
        {
            tag.putUUID(TAG_TARGET_ID, targetId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        String warheadName = tag.getString(TAG_WARHEAD);
        for (WarheadType type : WarheadType.values())
        {
            if (type.getRegistryName().equals(warheadName))
            {
                warhead = type;
                break;
            }
        }
        blastSize = tag.getFloat(TAG_SIZE);
        flightMode = FlightMode.byName(tag.getString(TAG_MODE));
        fuel = tag.getInt(TAG_FUEL);
        fuse = tag.getInt(TAG_FUSE);
        speed = tag.getDouble(TAG_SPEED);
        if (tag.contains(TAG_TARGET_POS + "X"))
        {
            targetPos = new Vec3(tag.getDouble(TAG_TARGET_POS + "X"), tag.getDouble(TAG_TARGET_POS + "Y"), tag.getDouble(TAG_TARGET_POS + "Z"));
        }
        if (tag.hasUUID(TAG_TARGET_ID))
        {
            targetId = tag.getUUID(TAG_TARGET_ID);
        }
    }
}