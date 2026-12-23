package icbm.evo.content.entity;

import icbm.evo.reg.ICBMItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Missile carrying an item — the 1.21.1 port of icbm.classic's EntityHeldItemMissile.
 * The carried stack is synced to clients (for rendering) and dropped at the detonation point.
 */
public class EntityHeldItemMissile extends EntityMissileActionable
{
    private static final EntityDataAccessor<ItemStack> CARRIED =
            SynchedEntityData.defineId(EntityHeldItemMissile.class, EntityDataSerializers.ITEM_STACK);

    public EntityHeldItemMissile(EntityType<? extends ThrowableProjectile> type, Level level)
    {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        builder.define(CARRIED, ItemStack.EMPTY);
    }

    public void setCarried(ItemStack stack)
    {
        entityData.set(CARRIED, stack.copyWithCount(1));
    }

    public ItemStack getCarried()
    {
        return entityData.get(CARRIED);
    }

    /** Renders the carried stack (like the original); falls back to the held-item missile item. */
    @Override
    public ItemStack getItem()
    {
        ItemStack carried = getCarried();
        return carried.isEmpty() ? ICBMItems.HELD_ITEM_MISSILE.get().getDefaultInstance() : carried;
    }

    @Override
    protected void onDetonate(ServerLevel level)
    {
        ItemStack stack = getCarried();
        if (!stack.isEmpty())
        {
            ItemEntity dropped = new ItemEntity(level, getX(), getY(), getZ(), stack.copyWithCount(1));
            dropped.setDeltaMovement(getDeltaMovement().scale(0.3D));
            level.addFreshEntity(dropped);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        ItemStack stack = getCarried();
        if (!stack.isEmpty())
        {
            tag.put("Carried", stack.save(level().registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Carried"))
        {
            setCarried(ItemStack.parseOptional(level().registryAccess(), tag.getCompound("Carried")));
        }
    }
}