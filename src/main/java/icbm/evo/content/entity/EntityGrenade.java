package icbm.evo.content.entity;

import icbm.evo.blast.ExplosionEngine;
import icbm.evo.blast.WarheadType;
import icbm.evo.reg.ICBMItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Thrown grenade — the 1.21.1 port of icbm.classic's EntityGrenade.
 * Bounces under gravity and detonates its warhead when the fuse runs out (timer-only,
 * matching the original; it does not detonate on impact).
 */
public class EntityGrenade extends ThrowableProjectile implements ItemSupplier
{
    private static final String TAG_FUSE = "Fuse";
    private static final String TAG_WARHEAD = "Warhead";
    private static final String TAG_SIZE = "BlastSize";

    private int fuse = 40;
    private WarheadType warhead = WarheadType.CONDENSED;
    private float blastSize = 1.0F;

    public EntityGrenade(EntityType<? extends ThrowableProjectile> type, Level level)
    {
        super(type, level);
    }

    public EntityGrenade(EntityType<? extends ThrowableProjectile> type, LivingEntity shooter, Level level)
    {
        super(type, shooter.getX(), shooter.getEyeY() - 0.1D, shooter.getZ(), level);
        setOwner(shooter);
    }

    public void setFuse(int fuse)
    {
        this.fuse = fuse;
    }

    public void setWarhead(WarheadType warhead)
    {
        this.warhead = warhead;
    }

    public void setBlastSize(float size)
    {
        this.blastSize = size;
    }

    @Override
    public ItemStack getItem()
    {
        return ICBMItems.GRENADE.get().getDefaultInstance();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
    }

    @Override
    public void tick()
    {
        if (!level().isClientSide() && --fuse <= 0)
        {
            if (level() instanceof ServerLevel server)
            {
                Vec3 pos = position();
                ExplosionEngine.detonate(server, getOwner(), pos, warhead, blastSize);
            }
            discard();
            return;
        }
        super.tick();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        tag.putInt(TAG_FUSE, fuse);
        tag.putString(TAG_WARHEAD, warhead.getRegistryName());
        tag.putFloat(TAG_SIZE, blastSize);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        fuse = tag.getInt(TAG_FUSE);
        String name = tag.getString(TAG_WARHEAD);
        for (WarheadType type : WarheadType.values())
        {
            if (type.getRegistryName().equals(name))
            {
                warhead = type;
                break;
            }
        }
        blastSize = tag.getFloat(TAG_SIZE);
    }
}