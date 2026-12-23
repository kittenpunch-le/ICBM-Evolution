package icbm.evo.entity;

import icbm.evo.blast.BlastEmp;
import icbm.evo.blast.EmpReceiver;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A thrown grenade. Bounces around until its fuse runs out. */
public class GrenadeEntity extends Projectile implements EmpReceiver {
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(GrenadeEntity.class, EntityDataSerializers.ITEM_STACK);

    private int fuse = 100;

    public GrenadeEntity(EntityType<? extends GrenadeEntity> type, Level level) {
        super(type, level);
    }

    /** @param energy how hard it is thrown, from 0 to 1 */
    public static GrenadeEntity throwFrom(LivingEntity thrower, ItemStack stack, float energy) {
        GrenadeEntity grenade = new GrenadeEntity(ICBMEntities.GRENADE.get(), thrower.level());
        grenade.setStack(stack);
        grenade.setOwner(thrower);
        Vec3 side = Vec3.directionFromRotation(0, thrower.getYRot() + 90).scale(0.16);
        grenade.setPos(thrower.getX() + side.x, thrower.getEyeY() - 0.1, thrower.getZ() + side.z);
        grenade.shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0, 1.8F * energy, 1);
        return grenade;
    }

    public void setStack(ItemStack stack) {
        entityData.set(STACK, stack.copyWithCount(1));
        fuse = getExplosive().getFuse().grenade();
    }

    public ItemStack getStack() {
        return entityData.get(STACK);
    }

    public Explosive getExplosive() {
        Explosive explosive = ExplosiveItem.of(getStack());
        return explosive == null ? Explosive.CONDENSED : explosive;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        if (motion.horizontalDistanceSqr() > 1.0E-6) {
            updateRotation();
        }
        move(MoverType.SELF, motion);
        float drag = isInWater() ? 0.8F : 0.98F;
        if (onGround()) {
            drag *= 0.5F;
        }
        setDeltaMovement(getDeltaMovement().scale(drag).subtract(0, 0.03, 0));
        if (level() instanceof ServerLevel level) {
            if (fuse-- <= 0) {
                discard();
                ExplosiveItem.detonate(getStack(), BlastContext.at(level, position().add(0, 0.3, 0)).from(this, getOwner()));
            }
        } else {
            level().addParticle(getExplosive().hasFieryFuse() ? ParticleTypes.LAVA : ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 0, 0, 0);
        }
    }

    @Override
    public void onEmp(BlastEmp emp, Vec3 at) {
        spawnAtLocation(getStack());
        discard();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STACK, ItemStack.EMPTY);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(STACK, ItemStack.parseOptional(registryAccess(), tag.getCompound("explosive")));
        fuse = tag.getInt("fuse");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("explosive", getStack().saveOptional(registryAccess()));
        tag.putInt("fuse", fuse);
    }
}
