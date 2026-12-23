package icbm.evo.content.entity;

import icbm.evo.reg.ICBMDamages;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Explosive fragment / shrapnel — the 1.21.1 port of icbm.classic's EntityFragments.
 * Spawned by shrapnel and fragmentation warheads. Arcs under gravity, damages living
 * entities on contact, and is consumed on block impact or after a short lifetime.
 */
public class EntityFragments extends ThrowableProjectile
{
    private static final String TAG_DAMAGE = "Damage";

    private int life = 40;
    private float damage = 4.0F;

    public EntityFragments(EntityType<? extends ThrowableProjectile> type, Level level)
    {
        super(type, level);
    }

    public EntityFragments(EntityType<? extends ThrowableProjectile> type, double x, double y, double z, Level level)
    {
        super(type, x, y, z, level);
    }

    public void setDamage(float damage)
    {
        this.damage = damage;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
    }

    @Override
    public void tick()
    {
        if (!level().isClientSide() && --life <= 0)
        {
            discard();
            return;
        }
        super.tick();
    }

    @Override
    protected void onHitEntity(EntityHitResult result)
    {
        if (level().isClientSide())
        {
            return;
        }
        Entity hit = result.getEntity();
        if (hit != getOwner())
        {
            hit.hurt(new DamageSource(ICBMDamages.SHRAPNEL, getOwner()), damage);
            Vec3 diff = hit.position().subtract(position());
            double len = diff.length();
            if (len > 1.0E-4)
            {
                Vec3 norm = diff.scale(1.0 / len);
                hit.push(norm.x * 0.8D, 0.35D, norm.z * 0.8D);
            }
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result)
    {
        if (!level().isClientSide())
        {
            discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        tag.putFloat(TAG_DAMAGE, damage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        damage = tag.getFloat(TAG_DAMAGE);
    }
}