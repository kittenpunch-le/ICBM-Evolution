package icbm.evo.blast;

import icbm.evo.ICBMConfig;
import icbm.evo.util.Protection;
import com.mojang.datafixers.util.Pair;
import icbm.evo.explosive.BlastContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A plain explosion that can also shove or pull. */
public class BlastTNT extends Blast {
    public enum Push {NONE, ATTRACT, REPEL}

    private static final int RAYS = 16;
    private static final double PUSH_RANGE = 12;

    protected final Set<BlockPos> affected = new LinkedHashSet<>();
    private double damage = 10;
    private Push push = Push.NONE;

    public BlastTNT(BlastContext context, double size) {
        super(context, size);
    }

    public BlastTNT damage(double damage) {
        this.damage = damage;
        return this;
    }

    public BlastTNT push(Push push) {
        this.push = push;
        return this;
    }

    @Override
    public void detonate() {
        collectBlocks();
        particles(radius >= 2 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, x, y, z, 1, 0, 0);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4, randomPitch());

        List<Entity> entities = entitiesWithin(Math.max(radius * 2, PUSH_RANGE + 1));
        affected.removeIf(at -> !Protection.canChange(level, at));
        explosion.getToBlow().addAll(affected);
        // Lets protection mods take blocks and entities out of the blast
        EventHooks.onExplosionDetonate(level, explosion, entities, radius * 2);
        if (!ICBMConfig.PROTECT_CLAIMS.get()) {
            explosion.getToBlow().clear();
            explosion.getToBlow().addAll(affected);
        }
        for (Entity entity : entities) {
            if (push == Push.NONE) {
                damageEntity(entity, radius, damage);
            } else {
                pushEntity(entity, radius * 4);
            }
        }
        destroyBlocks(explosion.getToBlow());
    }

    protected void collectBlocks() {
        for (int rx = 0; rx < RAYS; rx++) {
            for (int ry = 0; ry < RAYS; ry++) {
                for (int rz = 0; rz < RAYS; rz++) {
                    if (rx == 0 || rx == RAYS - 1 || ry == 0 || ry == RAYS - 1 || rz == 0 || rz == RAYS - 1) {
                        castRay(new Vec3(rx / (RAYS - 1.0) * 2 - 1, ry / (RAYS - 1.0) * 2 - 1, rz / (RAYS - 1.0) * 2 - 1).normalize());
                    }
                }
            }
        }
    }

    private void castRay(Vec3 dir) {
        float energy = radius * (0.7F + random.nextFloat() * 0.6F);
        final float step = 0.3F;
        double px = x, py = y, pz = z;
        for (; energy > 0; energy -= step * 0.75F) {
            BlockPos at = BlockPos.containing(px, py, pz);
            if (!level.isInWorldBounds(at)) {
                return;
            }
            BlockState state = level.getBlockState(at);
            if (!state.isAir()) {
                energy -= (resistance(at, state) + 0.3F) * step;
                if (energy > 0) {
                    affected.add(at);
                }
            }
            px += dir.x * step;
            py += dir.y * step;
            pz += dir.z * step;
        }
    }

    protected void destroyBlocks(List<BlockPos> blocks) {
        List<Pair<ItemStack, BlockPos>> drops = new ArrayList<>();
        for (BlockPos at : blocks) {
            level.getBlockState(at).onExplosionHit(level, at, explosion, (stack, dropPos) -> drops.add(Pair.of(stack, dropPos)));
        }
        drops.forEach(drop -> Block.popResource(level, drop.getSecond(), drop.getFirst()));
    }

    private void pushEntity(Entity entity, double force) {
        double distance = Math.sqrt(entity.distanceToSqr(pos)) / PUSH_RANGE;
        Vec3 away = entity.position().subtract(pos);
        if (distance > 1 || away.lengthSqr() < 1.0E-8) {
            return;
        }
        double strength = force * (entity instanceof Player ? 0.5 : 1) * (push == Push.ATTRACT ? -distance : 1 - distance);
        push(entity, away.normalize().scale(strength));
    }
}
