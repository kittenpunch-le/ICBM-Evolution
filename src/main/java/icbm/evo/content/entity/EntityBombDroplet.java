package icbm.evo.content.entity;

import icbm.evo.blast.ExplosionEngine;
import icbm.evo.blast.WarheadType;
import icbm.evo.reg.ICBMItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Cluster bomblet — the 1.21.1 port of icbm.classic's EntityBombDroplet.
 * Scattered by the CLUSTER warhead; falls under gravity and detonates a small condensed
 * blast on impact with a block/entity or when its fuse expires.
 */
public class EntityBombDroplet extends ThrowableProjectile implements ItemSupplier
{
    private static final String TAG_FUSE = "Fuse";

    private int fuse = 100;
    private boolean impacted;

    public EntityBombDroplet(EntityType<? extends ThrowableProjectile> type, Level level)
    {
        super(type, level);
    }

    public EntityBombDroplet(EntityType<? extends ThrowableProjectile> type, double x, double y, double z, Level level)
    {
        super(type, x, y, z, level);
    }

    public void setFuse(int fuse)
    {
        this.fuse = fuse;
    }

    @Override
    public ItemStack getItem()
    {
        return ICBMItems.EXPLOSIVE_BOMBLET.get().getDefaultInstance();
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
            explode();
            return;
        }
        super.tick();
    }

    @Override
    protected void onHitBlock(BlockHitResult result)
    {
        explode();
    }

    @Override
    protected void onHitEntity(EntityHitResult result)
    {
        explode();
    }

    private void explode()
    {
        if (impacted || level().isClientSide())
        {
            return;
        }
        impacted = true;
        if (level() instanceof ServerLevel server)
        {
            ExplosionEngine.detonate(server, getOwner(), position(), WarheadType.CONDENSED, 0.75D);
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        tag.putInt(TAG_FUSE, fuse);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        fuse = tag.getInt(TAG_FUSE);
    }
}