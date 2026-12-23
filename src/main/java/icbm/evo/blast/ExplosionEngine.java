package icbm.evo.blast;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import icbm.evo.content.entity.EntityBombDroplet;
import icbm.evo.content.entity.EntityFragments;
import icbm.evo.reg.ICBMDamages;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ICBM explosion engine — a 1.21.1 port of the 1.12 blast core
 * (icbm.classic.content.blast.Blast + thread.ThreadLargeExplosion).
 *
 * <p>Block destruction uses the original raycast-sphere algorithm: a sphere of rays is
 * cast from the blast center, each ray carrying "energy" that is consumed as it travels
 * (per half-block step plus the block's explosion resistance). Blocks are destroyed while
 * a ray still has energy left. Entity damage uses the original quadratic distance falloff
 * scaled by local block density.</p>
 *
 * <p>1.21 block resistances are roughly 3x the 1.12 values, so resistance consumption is
 * scaled by {@link #RESISTANCE_SCALE} to preserve the original destruction feel.</p>
 */
public final class ExplosionEngine
{
    /** Energy consumed per 0.5-block ray step (0.3 * 0.75 * 5 in the original). */
    private static final float POWER_PER_HALF_STEP = 1.125F;

    /** Maps 1.21 resistances onto 1.12-equivalent consumption (stone 6 -> ~2). */
    private static final float RESISTANCE_SCALE = 0.34F;

    /** Breaching warheads ignore most resistance. */
    private static final float BREACH_RESISTANCE_SCALE = 0.05F;

    private ExplosionEngine()
    {
    }

    /**
     * Detonates a warhead of the given type at {@code pos}.
     *
     * @param level     the server level (client calls are ignored)
     * @param source    the entity responsible (missile / thrower), may be null
     * @param pos       blast center
     * @param type      warhead type
     * @param sizeScale multiplies both radius and power (the missile's blast size)
     */
    public static void detonate(ServerLevel level, @Nullable Entity source, Vec3 pos, WarheadType type, double sizeScale)
    {
        if (level.isClientSide())
        {
            return;
        }

        double radius = type.getRadius() * sizeScale;
        float power = type.getPower() * (float) sizeScale;
        RandomSource rand = level.getRandom();

        // --- sound (scaled by size) ---
        float volume = Mth.clamp(2.0F + (float) radius * 0.35F, 2.0F, 16.0F);
        float pitch = Mth.clamp(1.0F - (float) radius * 0.01F, 0.5F, 1.2F);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, volume, pitch);

        // --- central flash + smoke ---
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        int smokeCount = Mth.clamp((int) (radius * 8), 20, 400);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, smokeCount, radius * 0.5, radius * 0.5, radius * 0.5, 0.08);

        // --- block destruction ---
        if (power > 0.0F)
        {
            destroyBlocks(level, pos, radius, power, source, type.getEffect() == WarheadType.Effect.BREACHING);
        }

        // --- entity damage ---
        if (power > 0.0F)
        {
            damageEntities(level, pos, radius, power, source);
        }

        // --- special effect ---
        applyEffect(level, source, pos, radius, type);
    }

    // ------------------------------------------------------------------
    // Block destruction (raycast sphere — port of ThreadLargeExplosion)
    // ------------------------------------------------------------------

    private static void destroyBlocks(ServerLevel level, Vec3 center, double radius, float energy,
                                      @Nullable Entity source, boolean breach)
    {
        RandomSource rand = level.getRandom();
        int steps = Mth.ceil((float) (Math.PI * radius));
        if (steps < 1)
        {
            steps = 1;
        }

        for (int phi = 0; phi < 2 * steps; phi++)
        {
            for (int theta = 0; theta < steps; theta++)
            {
                float power = energy - energy * rand.nextFloat() * 0.5F;
                double yaw = Math.PI * 2.0 / steps * phi;
                double pitch = Math.PI / steps * theta;
                double dx = Math.sin(pitch) * Math.cos(yaw) * 0.5;
                double dy = Math.cos(pitch) * 0.5;
                double dz = Math.sin(pitch) * Math.sin(yaw) * 0.5;

                double x = center.x;
                double y = center.y;
                double z = center.z;
                BlockPos prev = null;

                while (center.distanceToSqr(x, y, z) <= radius * radius && power > 0.0F)
                {
                    power -= POWER_PER_HALF_STEP;
                    BlockPos pos = BlockPos.containing(x, y, z);
                    if (!pos.equals(prev))
                    {
                        if (level.isLoaded(pos))
                        {
                            BlockState state = level.getBlockState(pos);
                            if (!state.isAir() && state.getFluidState().isEmpty())
                            {
                                float resistance = state.getBlock().getExplosionResistance();
                                power -= resistance * (breach ? BREACH_RESISTANCE_SCALE : RESISTANCE_SCALE);
                                if (power > 0.0F)
                                {
                                    level.destroyBlock(pos, true, source, 8);
                                }
                            }
                        }
                    }
                    prev = pos;
                    x += dx;
                    y += dy;
                    z += dz;
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Entity damage (quadratic falloff * block density — port of Blast.doDamageEntities)
    // ------------------------------------------------------------------

    private static void damageEntities(ServerLevel level, Vec3 center, double radius, float power, @Nullable Entity source)
    {
        AABB area = new AABB(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        List<Entity> entities = level.getEntities((Entity) null, area, e -> e.isAlive());
        DamageSource damageSource = new DamageSource(ICBMDamages.EXPLOSION, source);

        for (Entity entity : entities)
        {
            if (entity == source)
            {
                continue;
            }

            double dist = Math.sqrt(center.distanceTo(entity.position())) / radius;
            if (dist > 1.0)
            {
                continue;
            }

            Vec3 diff = entity.position().subtract(center);
            double len = diff.length();
            Vec3 norm = len > 1.0E-4 ? diff.scale(1.0 / len) : Vec3.ZERO;

            double density = blockDensity(level, entity);
            double damageScale = (1.0 - dist) * density;
            int damage = (int) (((damageScale * damageScale + damageScale) / 2.0) * 8.0 * power + 1.0);

            if (damage > 0)
            {
                entity.hurt(damageSource, damage);
            }

            // knockback along the blast normal, respecting explosion knockback resistance
            double resist = entity instanceof LivingEntity living
                    ? living.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE)
                    : 0.0;
            double kb = damageScale * (1.0 - resist);
            if (kb > 0.0)
            {
                entity.push(norm.x * kb, norm.y * kb + 0.2, norm.z * kb);
            }
        }
    }

    /**
     * Approximates the fraction of the entity's bounding box that is open to the blast
     * (1.12 used World.getBlockDensity; the 1.21 equivalent is not exposed, so we sample).
     */
    private static double blockDensity(Level level, Entity entity)
    {
        AABB box = entity.getBoundingBox();
        double dx = box.maxX - box.minX;
        double dy = box.maxY - box.minY;
        double dz = box.maxZ - box.minZ;
        int open = 0;
        int total = 0;
        for (int i = 0; i < 3; i++)
        {
            double sx = box.minX + dx * (0.25 + 0.25 * i);
            for (int j = 0; j < 3; j++)
            {
                double sy = box.minY + dy * (0.25 + 0.25 * j);
                for (int k = 0; k < 3; k++)
                {
                    double sz = box.minZ + dz * (0.25 + 0.25 * k);
                    total++;
                    BlockState state = level.getBlockState(BlockPos.containing(sx, sy, sz));
                    if (state.isAir() || !state.getFluidState().isEmpty())
                    {
                        open++;
                    }
                }
            }
        }
        return total == 0 ? 1.0 : Mth.clamp((double) open / total, 0.1, 1.0);
    }

    // ------------------------------------------------------------------
    // Warhead special effects
    // ------------------------------------------------------------------

    private static void applyEffect(ServerLevel level, @Nullable Entity source, Vec3 pos, double radius, WarheadType type)
    {
        RandomSource rand = level.getRandom();
        List<LivingEntity> victims = livingInRadius(level, pos, radius);

        switch (type.getEffect())
        {
            case PLAIN -> { }

            case FIRE -> ignite(victims, 6.0F, rand);

            case SHRAPNEL -> spawnFragments(level, pos, 14, rand);

            case FRAGMENTATION -> spawnFragments(level, pos, 28, rand);

            case DEBILITATION -> {
                for (LivingEntity e : victims)
                {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 100, 1));
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                }
            }

            case CHEMICAL -> {
                for (LivingEntity e : victims)
                {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 80, 0));
                }
                gasParticles(level, pos, radius, new Vector3f(0.2F, 0.9F, 0.2F));
            }

            case ANVIL -> {
                int count = Mth.clamp((int) (radius * 2), 4, 12);
                for (int i = 0; i < count; i++)
                {
                    double ax = pos.x + (rand.nextDouble() - 0.5) * radius * 1.5;
                    double az = pos.z + (rand.nextDouble() - 0.5) * radius * 1.5;
                    BlockPos above = BlockPos.containing(ax, pos.y + 4 + rand.nextDouble() * 6, az);
                    if (level.isLoaded(above) && level.getBlockState(above).isAir())
                    {
                        FallingBlockEntity.fall(level, above, Blocks.ANVIL.defaultBlockState());
                    }
                }
            }

            case REPULSIVE -> radialImpulse(level, pos, radius, victims, 1.6);

            case ATTRACTIVE -> radialImpulse(level, pos, radius, victims, -1.2);

            case COLOR -> {
                for (int i = 0; i < 60; i++)
                {
                    Vector3f color = new Vector3f(rand.nextFloat(), rand.nextFloat(), rand.nextFloat());
                    level.sendParticles(new DustParticleOptions(color, 2.0F),
                            pos.x + (rand.nextDouble() - 0.5) * radius * 2,
                            pos.y + (rand.nextDouble() - 0.5) * radius * 2,
                            pos.z + (rand.nextDouble() - 0.5) * radius * 2,
                            3, radius * 0.3, radius * 0.3, radius * 0.3, 0.02);
                }
            }

            case SMOKE -> level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y, pos.z,
                    Mth.clamp((int) (radius * 20), 40, 500), radius * 0.6, radius * 0.6, radius * 0.6, 0.01);

            case CONTAGIOUS -> {
                for (LivingEntity e : victims)
                {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 120, 1));
                }
                gasParticles(level, pos, radius, new Vector3f(0.5F, 0.2F, 0.7F));
            }

            case SONIC -> {
                // strong outward shockwave over a larger area
                List<LivingEntity> wave = livingInRadius(level, pos, radius * 1.6);
                for (LivingEntity e : wave)
                {
                    Vec3 diff = e.position().subtract(pos);
                    double len = diff.length();
                    if (len > 1.0E-4 && len < radius * 1.6)
                    {
                        Vec3 norm = diff.scale(1.0 / len);
                        double force = 2.5 * (1.0 - len / (radius * 1.6));
                        e.push(norm.x * force, norm.y * force + 0.4, norm.z * force);
                    }
                }
                level.sendParticles(ParticleTypes.SONIC_BOOM, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            }

            case BREACHING -> {
                // extra destruction is already applied via the breach flag in destroyBlocks
                level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 40, radius * 0.4, radius * 0.4, radius * 0.4, 0.2);
            }

            case THERMOBARIC -> {
                // secondary fuel-air explosions around the main blast
                int count = Mth.clamp((int) (radius * 2), 5, 14);
                for (int i = 0; i < count; i++)
                {
                    double ox = (rand.nextDouble() - 0.5) * radius * 1.4;
                    double oy = (rand.nextDouble() - 0.5) * radius * 0.8;
                    double oz = (rand.nextDouble() - 0.5) * radius * 1.4;
                    detonate(level, source, pos.add(ox, oy, oz), WarheadType.CONDENSED, 0.6);
                }
                ignite(victims, 8.0F, rand);
            }

            case CLUSTER -> {
                int count = Mth.clamp((int) (radius * 3), 8, 20);
                for (int i = 0; i < count; i++)
                {
                    double theta = rand.nextDouble() * Math.PI * 2.0;
                    double speed = 0.6 + rand.nextDouble() * 0.8;
                    EntityBombDroplet droplet = new EntityBombDroplet(ICBMEntities.BOMB_DROPLET.get(),
                            pos.x, pos.y + 0.5, pos.z, level);
                    droplet.setDeltaMovement(Math.cos(theta) * speed, 0.9 + rand.nextDouble() * 0.5, Math.sin(theta) * speed);
                    level.addFreshEntity(droplet);
                }
            }

            case NUCLEAR -> {
                ignite(victims, 10.0F, rand);
                level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, 300, radius * 0.7, radius * 0.7, radius * 0.7, 0.12);
                // lingering radiation: poison + wither-style chip damage
                for (LivingEntity e : livingInRadius(level, pos, radius * 1.3))
                {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 160, 1));
                    e.hurt(new DamageSource(ICBMDamages.RADIATION, source), 4.0F);
                }
            }

            case EMP -> {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z,
                        Mth.clamp((int) (radius * 12), 30, 300), radius * 0.6, radius * 0.6, radius * 0.6, 0.05);
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 3.0F, 0.6F);
                for (LivingEntity e : victims)
                {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 60, 0));
                }
            }

            case EXOTHERMIC -> {
                ignite(victims, 8.0F, rand);
                setFirePatches(level, pos, radius * 0.7, rand, 24);
            }

            case ENDOTHERMIC -> freezeArea(level, pos, radius, rand);

            case ANTIGRAVITATIONAL -> {
                for (LivingEntity e : victims)
                {
                    e.setDeltaMovement(e.getDeltaMovement().x, 1.2, e.getDeltaMovement().z);
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 140, 0));
                }
                level.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y, pos.z, 60, radius * 0.5, radius * 0.5, radius * 0.5, 0.02);
            }

            case ENDER -> {
                for (LivingEntity e : victims)
                {
                    double tx = pos.x + (rand.nextDouble() - 0.5) * 16.0;
                    double tz = pos.z + (rand.nextDouble() - 0.5) * 16.0;
                    double ty = Mth.clamp(pos.y + (rand.nextDouble() - 0.5) * 8.0, level.getMinBuildHeight() + 1, level.getMaxBuildHeight() - 1);
                    e.teleportTo(level, tx, ty, tz, java.util.Set.of(), e.getYRot(), e.getXRot());
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY(), e.getZ(), 20, 0.3, 0.3, 0.3, 0.1);
                }
            }

            case MUTATION -> mutateBlocks(level, pos, radius, rand);

            case ROT -> {
                for (LivingEntity e : victims)
                {
                    e.hurt(new DamageSource(ICBMDamages.RADIATION, source), 3.0F);
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 60, 0));
                }
                level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 60, radius * 0.5, radius * 0.5, radius * 0.5, 0.02);
            }

            case ANTIMATTER -> {
                level.sendParticles(ParticleTypes.DRAGON_BREATH, pos.x, pos.y, pos.z, 200, radius * 0.6, radius * 0.6, radius * 0.6, 0.15);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 120, radius * 0.5, radius * 0.5, radius * 0.5, 0.1);
            }

            case REDMATTER -> {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.x, pos.y, pos.z, 120, radius * 0.5, radius * 0.5, radius * 0.5, 0.1);
                level.sendParticles(ParticleTypes.DRAGON_BREATH, pos.x, pos.y, pos.z, 80, radius * 0.4, radius * 0.4, radius * 0.4, 0.05);
            }

            default -> { }
        }
    }

    // ------------------------------------------------------------------
    // Effect helpers
    // ------------------------------------------------------------------

    private static List<LivingEntity> livingInRadius(ServerLevel level, Vec3 pos, double radius)
    {
        AABB area = new AABB(pos.x - radius, pos.y - radius, pos.z - radius,
                pos.x + radius, pos.y + radius, pos.z + radius);
        return level.getEntitiesOfClass(LivingEntity.class, area, e -> e.isAlive());
    }

    private static void ignite(List<LivingEntity> victims, float seconds, RandomSource rand)
    {
        for (LivingEntity e : victims)
        {
            e.igniteForSeconds(seconds * (0.6F + rand.nextFloat() * 0.8F));
        }
    }

    private static void spawnFragments(ServerLevel level, Vec3 pos, int count, RandomSource rand)
    {
        for (int i = 0; i < count; i++)
        {
            double theta = rand.nextDouble() * Math.PI * 2.0;
            double pitch = (rand.nextDouble() - 0.5) * Math.PI * 0.5;
            double speed = 1.2 + rand.nextDouble() * 1.4;
            EntityFragments frag = new EntityFragments(ICBMEntities.BLOCK_FRAGMENT.get(), pos.x, pos.y, pos.z, level);
            frag.setDeltaMovement(Math.cos(theta) * Math.cos(pitch) * speed, Math.sin(pitch) * speed + 0.3, Math.sin(theta) * Math.cos(pitch) * speed);
            level.addFreshEntity(frag);
        }
    }

    private static void radialImpulse(ServerLevel level, Vec3 pos, double radius, List<LivingEntity> victims, double strength)
    {
        for (LivingEntity e : victims)
        {
            Vec3 diff = e.position().subtract(pos);
            double len = diff.length();
            if (len > 1.0E-4 && len < radius)
            {
                Vec3 norm = diff.scale(1.0 / len);
                double force = strength * (1.0 - len / radius);
                e.push(norm.x * force, norm.y * force, norm.z * force);
            }
        }
    }

    private static void gasParticles(ServerLevel level, Vec3 pos, double radius, Vector3f color)
    {
        for (int i = 0; i < 30; i++)
        {
            level.sendParticles(new DustParticleOptions(color, 3.0F),
                    pos.x + (level.getRandom().nextDouble() - 0.5) * radius * 2,
                    pos.y + (level.getRandom().nextDouble() - 0.5) * radius * 2,
                    pos.z + (level.getRandom().nextDouble() - 0.5) * radius * 2,
                    4, radius * 0.3, radius * 0.3, radius * 0.3, 0.01);
        }
    }

    private static void setFirePatches(ServerLevel level, Vec3 pos, double radius, RandomSource rand, int patches)
    {
        for (int i = 0; i < patches; i++)
        {
            BlockPos p = BlockPos.containing(
                    pos.x + (rand.nextDouble() - 0.5) * radius * 2,
                    pos.y + (rand.nextDouble() - 0.5) * radius,
                    pos.z + (rand.nextDouble() - 0.5) * radius * 2);
            if (level.isLoaded(p) && level.getBlockState(p).isAir() && !level.getBlockState(p.below()).isAir())
            {
                level.setBlock(p, Blocks.FIRE.defaultBlockState(), 3);
            }
        }
    }

    private static void freezeArea(ServerLevel level, Vec3 pos, double radius, RandomSource rand)
    {
        BlockPos min = BlockPos.containing(pos.x - radius, pos.y - radius, pos.z - radius);
        BlockPos max = BlockPos.containing(pos.x + radius, pos.y + radius, pos.z + radius);
        // limit the scan volume so large radii don't stall the server thread
        int span = Mth.ceil(radius);
        if (max.getX() - min.getX() > span * 2 + 2 || max.getY() - min.getY() > span * 2 + 2 || max.getZ() - min.getZ() > span * 2 + 2)
        {
            return;
        }
        for (BlockPos p : BlockPos.betweenClosed(min, max))
        {
            if (!level.isLoaded(p))
            {
                continue;
            }
            BlockState state = level.getBlockState(p);
            if (!state.getFluidState().isEmpty())
            {
                level.setBlock(p, rand.nextBoolean() ? Blocks.FROSTED_ICE.defaultBlockState() : Blocks.ICE.defaultBlockState(), 3);
            }
            else if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE))
            {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    private static void mutateBlocks(ServerLevel level, Vec3 pos, double radius, RandomSource rand)
    {
        BlockState[] mutations = { Blocks.COBBLESTONE.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
                Blocks.DIRT.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.SAND.defaultBlockState() };
        int attempts = Mth.clamp((int) (radius * 6), 10, 80);
        for (int i = 0; i < attempts; i++)
        {
            BlockPos p = BlockPos.containing(
                    pos.x + (rand.nextDouble() - 0.5) * radius * 2,
                    pos.y + (rand.nextDouble() - 0.5) * radius * 2,
                    pos.z + (rand.nextDouble() - 0.5) * radius * 2);
            if (level.isLoaded(p))
            {
                BlockState state = level.getBlockState(p);
                if (state.is(Blocks.STONE) || state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK))
                {
                    level.setBlock(p, mutations[rand.nextInt(mutations.length)], 3);
                }
            }
        }
    }
}