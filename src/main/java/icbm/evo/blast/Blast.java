package icbm.evo.blast;

import icbm.evo.util.Protection;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Something that goes bang. Runs on the server only. */
public abstract class Blast {
    public Explosive type = Explosive.CONDENSED;
    protected final BlastContext context;
    protected final ServerLevel level;
    protected final RandomSource random;
    protected final double x, y, z;
    protected final Vec3 pos;
    protected final BlockPos blockPos;
    protected final float radius;
    /** Handed to vanilla code that wants to know which explosion hit a block. */
    protected final Explosion explosion;

    protected Blast(BlastContext context, double size) {
        this.context = context;
        this.level = context.level();
        this.random = level.random;
        this.pos = context.pos();
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
        this.blockPos = BlockPos.containing(pos);
        this.radius = (float) Math.max(minRadius(), size * context.scale());
        this.explosion = new Explosion(level, context.source(), damageSource(), null, x, y, z, radius, false,
            Explosion.BlockInteraction.DESTROY_WITH_DECAY, net.minecraft.core.particles.ParticleTypes.EXPLOSION,
            net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE);
    }

    public BlastContext getContext() {
        return context;
    }

    public float getRadius() {
        return radius;
    }

    protected float minRadius() {
        return 3;
    }

    public abstract void detonate();

    protected DamageSource damageSource() {
        return level.damageSources().explosion(context.source(), context.owner());
    }

    protected AABB area(double range) {
        return new AABB(x - range, y - range, z - range, x + range, y + range, z + range);
    }

    protected List<Entity> entitiesWithin(double range) {
        return level.getEntities(context.source(), area(range), e -> e.isAlive() && !(e instanceof icbm.evo.entity.BlastEntity) && !Protection.isSheltered(e));
    }

    /** Hurts and throws back everything near the blast, less so with distance and behind cover. */
    protected void damageEntities(double range, double power) {
        for (Entity entity : entitiesWithin(range * 2)) {
            damageEntity(entity, range, power);
        }
    }

    protected void damageEntity(Entity entity, double range, double power) {
        if (entity.ignoreExplosion(explosion) || Protection.isSheltered(entity)) {
            return;
        }
        double distance = Math.sqrt(entity.distanceToSqr(pos)) / range;
        if (distance > 1) {
            return;
        }
        Vec3 away = new Vec3(entity.getX() - x, entity.getEyeY() - y, entity.getZ() - z);
        if (away.lengthSqr() < 1.0E-8) {
            away = new Vec3(0, 1, 0);
        }
        double scale = (1 - distance) * Explosion.getSeenPercent(pos, entity);
        float damage = (float) Math.min(Float.MAX_VALUE, (int) ((scale * scale + scale) / 2 * 8 * power + 1));
        entity.hurt(damageSource(), damage);
        push(entity, away.normalize().scale(scale));
    }

    /** Adds velocity and makes sure players feel it too. */
    public static void push(Entity entity, Vec3 motion) {
        entity.setDeltaMovement(entity.getDeltaMovement().add(motion));
        entity.hasImpulse = true;
        if (entity instanceof Player) {
            entity.hurtMarked = true;
        }
    }

    public Vec3 getPos() {
        return pos;
    }

    protected static boolean isUntouchable(Entity entity) {
        return entity.isSpectator() || entity instanceof Player player && player.isCreative();
    }

    /** How much blast energy a block soaks up. */
    protected float resistance(BlockPos pos, BlockState state) {
        return Math.max(state.getExplosionResistance(level, pos, explosion), state.getFluidState().getExplosionResistance(level, pos, explosion));
    }

    /** Removes a block with no drops, but still sets off explosives. */
    protected void clearBlock(BlockPos pos, int flags) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || !Protection.canChange(level, pos)) {
            return;
        }
        if (isExplosiveBlock(state)) {
            state.onBlockExploded(level, pos, explosion);
        } else {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags | Block.UPDATE_SUPPRESS_DROPS);
        }
    }

    public static boolean isExplosiveBlock(BlockState state) {
        return state.getBlock() instanceof TntBlock || state.getBlock() instanceof icbm.evo.block.ExplosiveBlock;
    }

    protected float randomPitch() {
        return (1.0F + (random.nextFloat() - random.nextFloat()) * 0.2F) * 0.7F;
    }

    /** Spawns particles that can be seen from far away. */
    protected void particles(ParticleOptions particle, double px, double py, double pz, int count, double spread, double speed) {
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, particle, true, px, py, pz, count, spread, spread, spread, speed);
        }
    }

    @Nullable
    protected Entity owner() {
        return context.owner() != null ? context.owner() : context.source();
    }
}
