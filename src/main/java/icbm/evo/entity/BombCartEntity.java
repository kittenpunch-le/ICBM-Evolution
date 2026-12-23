package icbm.evo.entity;

import icbm.evo.item.RadarGunItem;
import icbm.evo.block.ExplosiveBlock;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.reg.ICBMBlocks;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** A minecart with one of the mod's explosives in it. Works like a TNT minecart. */
public class BombCartEntity extends AbstractMinecart {
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(BombCartEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final byte PRIME_EVENT = 10;

    private int fuse = -1;
    @Nullable
    private Entity igniter;

    public BombCartEntity(EntityType<? extends BombCartEntity> type, Level level) {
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

    public Explosive getExplosive() {
        Explosive explosive = ExplosiveItem.of(getStack());
        return explosive == null ? Explosive.CONDENSED : explosive;
    }

    public int getFuse() {
        return fuse;
    }

    public boolean isPrimed() {
        return fuse >= 0;
    }

    public void prime() {
        fuse = getExplosive().getFuse().cart();
        if (!level().isClientSide) {
            level().broadcastEntityEvent(this, PRIME_EVENT);
            if (!isSilent()) {
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (RadarGunItem.transferTo(getStack(), player, hand, this::setStack)) {
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.interact(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (fuse > 0) {
            fuse--;
            level().addParticle(getExplosive().hasFieryFuse() ? ParticleTypes.LAVA : ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 0, 0, 0);
        } else if (fuse == 0) {
            explode();
        }
        if (horizontalCollision && getDeltaMovement().horizontalDistanceSqr() >= 0.01) {
            explode();
        }
    }

    public void explode() {
        if (level() instanceof ServerLevel level && !isRemoved()) {
            discard();
            ExplosiveItem.detonate(getStack(), BlastContext.at(level, position()).from(this, igniter));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.isOnFire()) {
            igniter = source.getEntity();
            explode();
        }
        return super.hurt(source, amount);
    }

    @Override
    public void destroy(DamageSource source) {
        boolean explosion = source.is(DamageTypeTags.IS_EXPLOSION);
        if (explosion || source.is(DamageTypeTags.IS_FIRE) || getDeltaMovement().horizontalDistanceSqr() >= 0.01) {
            igniter = source.getEntity();
            explode();
            return;
        }
        kill();
        if (level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            spawnAtLocation(getStack());
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        if (distance >= 3) {
            explode();
        }
        return super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public void activateMinecart(int x, int y, int z, boolean powered) {
        if (powered && !isPrimed()) {
            prime();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == PRIME_EVENT) {
            prime();
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public BlockState getDefaultDisplayBlockState() {
        return ICBMBlocks.EXPLOSIVES.get(getExplosive()).get().defaultBlockState().setValue(ExplosiveBlock.FACING, Direction.UP);
    }

    @Override
    public Type getMinecartType() {
        return Type.TNT;
    }

    @Override
    protected Item getDropItem() {
        return getStack().getItem();
    }

    @Override
    public ItemStack getPickResult() {
        return getStack().copy();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setStack(ItemStack.parseOptional(registryAccess(), tag.getCompound("explosive")));
        fuse = tag.contains("fuse") ? tag.getInt("fuse") : -1;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("explosive", getStack().saveOptional(registryAccess()));
        tag.putInt("fuse", fuse);
    }
}
