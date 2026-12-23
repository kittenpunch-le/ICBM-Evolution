package icbm.evo.entity;

import icbm.evo.blast.BlastEmp;
import icbm.evo.blast.EmpReceiver;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/** An explosive block that has been lit. */
public class PrimedExplosiveEntity extends Entity implements TraceableEntity, EmpReceiver {
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(PrimedExplosiveEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(PrimedExplosiveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Direction> FACING = SynchedEntityData.defineId(PrimedExplosiveEntity.class, EntityDataSerializers.DIRECTION);

    @Nullable
    private UUID owner;

    public PrimedExplosiveEntity(EntityType<? extends PrimedExplosiveEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    public PrimedExplosiveEntity(Level level, Vec3 pos, ItemStack stack, Direction facing, int fuse, @Nullable Entity owner) {
        this(ICBMEntities.PRIMED_EXPLOSIVE.get(), level);
        setPos(pos);
        double angle = random.nextDouble() * Math.PI * 2;
        setDeltaMovement(-Math.sin(angle) * 0.02, 0.2, -Math.cos(angle) * 0.02);
        entityData.set(STACK, stack.copyWithCount(1));
        entityData.set(FACING, facing);
        entityData.set(FUSE, fuse);
        this.owner = owner == null ? null : owner.getUUID();
    }

    public ItemStack getStack() {
        return entityData.get(STACK);
    }

    public Direction getFacing() {
        return entityData.get(FACING);
    }

    public int getFuse() {
        return entityData.get(FUSE);
    }

    public Explosive getExplosive() {
        Explosive explosive = ExplosiveItem.of(getStack());
        return explosive == null ? Explosive.CONDENSED : explosive;
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(getDeltaMovement().multiply(0.95, 1, 0.95).subtract(0, 0.045, 0));
        move(MoverType.SELF, getDeltaMovement());
        if (onGround()) {
            setDeltaMovement(getDeltaMovement().multiply(0.7, -0.5, 0.7));
        }
        if (level().isClientSide) {
            level().addParticle(getExplosive().hasFieryFuse() ? ParticleTypes.LAVA : ParticleTypes.SMOKE, getX(), getY() + 1, getZ(), 0, 0, 0);
            return;
        }
        int fuse = getFuse();
        entityData.set(FUSE, fuse - 1);
        if (fuse <= 1) {
            explode();
        }
    }

    public void explode() {
        if (level() instanceof ServerLevel level && !isRemoved()) {
            discard();
            ExplosiveItem.detonate(getStack(), BlastContext.at(level, position().add(0, getBbHeight() / 2, 0))
                .from(this, getOwner()).facing(getFacing().getOpposite()));
        }
    }

    @Nullable
    @Override
    public Entity getOwner() {
        return owner != null && level() instanceof ServerLevel level && level.getEntity(owner) instanceof LivingEntity living ? living : null;
    }

    /** The pulse fries the detonator, so it never goes off. */
    @Override
    public void onEmp(BlastEmp emp, Vec3 at) {
        spawnAtLocation(getStack());
        discard();
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STACK, ItemStack.EMPTY);
        builder.define(FUSE, 100);
        builder.define(FACING, Direction.NORTH);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(STACK, ItemStack.parseOptional(registryAccess(), tag.getCompound("explosive")));
        entityData.set(FUSE, tag.getInt("fuse"));
        entityData.set(FACING, Direction.from3DDataValue(tag.getInt("facing")));
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("explosive", getStack().saveOptional(registryAccess()));
        tag.putInt("fuse", getFuse());
        tag.putInt("facing", getFacing().get3DDataValue());
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
    }
}
