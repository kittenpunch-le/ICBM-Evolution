package icbm.evo.entity;

import icbm.evo.ICBMConfig;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.reg.ICBMDamage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Small bomb dropped by cluster missiles. */
public class BombletEntity extends ICBMProjectile {
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(BombletEntity.class, EntityDataSerializers.ITEM_STACK);

    private float health = ICBMConfig.BOMBLET_HEALTH.get().floatValue();

    public BombletEntity(EntityType<? extends BombletEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STACK, ItemStack.EMPTY);
    }

    public void setStack(ItemStack stack) {
        entityData.set(STACK, stack.copyWithCount(1));
    }

    public ItemStack getStack() {
        return entityData.get(STACK);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof BombletEntity) && super.canHitEntity(entity);
    }

    @Override
    protected void onImpact(HitResult hit) {
        explode(hit.getLocation());
    }

    private void explode(Vec3 at) {
        if (level() instanceof ServerLevel level && !isRemoved()) {
            discard();
            ExplosiveItem.detonate(getStack(), BlastContext.at(level, at).from(this, getOwner()));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) {
            return false;
        }
        health -= amount;
        if (health <= 0) {
            if (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FIRE)) {
                explode(position());
            } else {
                discard();
            }
        }
        return true;
    }

    @Override
    protected float getImpactDamage(Entity target, float speed) {
        return Mth.ceil(speed * ICBMConfig.BOMBLET_DAMAGE.get());
    }

    @Override
    protected DamageSource getImpactDamageSource(Entity target) {
        return ICBMDamage.of(level(), ICBMDamage.BOMBLET, this, getOwner());
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected Component getTypeName() {
        return getStack().isEmpty() ? super.getTypeName() : getStack().getHoverName();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("explosive", getStack().saveOptional(registryAccess()));
        tag.putFloat("health", health);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setStack(ItemStack.parseOptional(registryAccess(), tag.getCompound("explosive")));
        health = tag.getFloat("health");
    }
}
