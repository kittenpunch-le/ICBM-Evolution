package icbm.evo.entity;

import icbm.evo.ICBMConfig;
import icbm.evo.blast.BlastShrapnel;
import icbm.evo.reg.ICBMDamage;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A bit of shrapnel, an exploding fragment or a flying anvil. */
public class FragmentEntity extends ICBMProjectile {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(FragmentEntity.class, EntityDataSerializers.INT);
    /** Exploding fragments go off by themselves after this long. */
    private static final int FUSE = 40;

    public FragmentEntity(EntityType<? extends FragmentEntity> type, Level level) {
        super(type, level);
    }

    public static FragmentEntity create(Level level, BlastShrapnel.Kind kind) {
        FragmentEntity fragment = new FragmentEntity(ICBMEntities.FRAGMENT.get(), level);
        fragment.entityData.set(KIND, kind.ordinal());
        if (kind != BlastShrapnel.Kind.ANVIL) {
            fragment.setRemainingFireTicks(100);
        }
        return fragment;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, 0);
    }

    public BlastShrapnel.Kind getKind() {
        BlastShrapnel.Kind[] kinds = BlastShrapnel.Kind.values();
        return kinds[Mth.clamp(entityData.get(KIND), 0, kinds.length - 1)];
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (getKind() == BlastShrapnel.Kind.EXPLOSIVE) {
                level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 0, 0, 0);
            }
        } else if (!isRemoved() && getKind() == BlastShrapnel.Kind.EXPLOSIVE && tickCount >= FUSE) {
            explode();
        }
    }

    private void explode() {
        if (!isRemoved()) {
            discard();
            level().explode(this, getX(), getY(), getZ(), ICBMConfig.FRAGMENT_SIZE.get().floatValue(), true, Level.ExplosionInteraction.TNT);
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return ticksInAir >= 5 && !(entity instanceof FragmentEntity) && super.canHitEntity(entity);
    }

    @Override
    protected void hitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        if (getKind() == BlastShrapnel.Kind.EXPLOSIVE) {
            explode();
            return;
        }
        if (isOnFire() && !(target instanceof EnderMan)) {
            target.igniteForSeconds(5);
        }
        double speed = getDeltaMovement().length();
        DamageSource source = getKind() == BlastShrapnel.Kind.ANVIL
            ? level().damageSources().anvil(this)
            : ICBMDamage.of(level(), ICBMDamage.FRAGMENT, this, getOwner());
        int strength = getKind() == BlastShrapnel.Kind.ANVIL ? ICBMConfig.ANVIL_DAMAGE.get() : ICBMConfig.SHRAPNEL_DAMAGE.get();
        float damage = Mth.ceil(speed * strength);
        if (getKind() == BlastShrapnel.Kind.SHRAPNEL) {
            damage += random.nextInt((int) damage / 2 + 2);
        }
        if (target.hurt(source, damage)) {
            knockBack(target);
            playImpactSound();
            discard();
        } else {
            // Glances off
            setDeltaMovement(getDeltaMovement().scale(-0.1));
            setYRot(getYRot() + 180);
        }
    }

    @Override
    protected void onImpactBlock(BlockHitResult hit) {
        if (getKind() == BlastShrapnel.Kind.EXPLOSIVE) {
            explode();
        }
    }

    @Override
    protected void onImpact(HitResult hit) {
        if (random.nextBoolean()) {
            playImpactSound();
        }
        discard();
    }

    private void playImpactSound() {
        if (getKind() == BlastShrapnel.Kind.ANVIL) {
            playSound(SoundEvents.ANVIL_LAND, 1, 1.2F / (random.nextFloat() * 0.2F + 0.9F));
        } else {
            playSound(SoundEvents.ARROW_HIT, 1, 1.2F / (random.nextFloat() * 0.2F + 0.9F));
        }
    }

    @Override
    protected float getDrag() {
        return isInWater() ? 0.6F : 0.99F;
    }

    public net.minecraft.world.level.block.state.BlockState getDisplayBlock() {
        return Blocks.ANVIL.defaultBlockState();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("kind", entityData.get(KIND));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(KIND, tag.getInt("kind"));
    }
}
