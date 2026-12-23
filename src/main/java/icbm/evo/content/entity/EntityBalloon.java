package icbm.evo.content.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

/**
 * Payload balloon.
 * Phase 1 stub: ported identity only; behavior arrives in later phases.
 */
public class EntityBalloon extends Projectile
{
    public EntityBalloon(EntityType<? extends Projectile> type, Level level)
    {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
    }
}