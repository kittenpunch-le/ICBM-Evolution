package icbm.evo.util;

import icbm.evo.ICBMConfig;
import icbm.evo.reg.ICBMTags;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps blasts off land that somebody claimed. Claim mods such as FTB Chunks and MineColonies take their blocks out of the
 * explosion event, so a pretend explosion shows what they protect without knowing any of them. They claim whole chunks,
 * so one block is asked for each chunk, and the answer is kept for a moment.
 */
public final class Protection {
    private static final int KEEP_TICKS = 40;
    private static final int MAX_CHUNKS = 4096;
    /** For each chunk the time the answer goes stale, times two, plus one if protected. */
    private static final Map<ServerLevel, Long2LongMap> ANSWERS = new WeakHashMap<>();

    /** May the block be changed by a blast? Covers claims and blocks nothing in the mod may destroy. */
    public static boolean canChange(Level level, BlockPos pos) {
        return !level.getBlockState(pos).is(ICBMTags.BLAST_PROOF) && !isClaimed(level, pos);
    }

    /** Is the block on land that is protected from explosions? */
    public static boolean isClaimed(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !ICBMConfig.PROTECT_CLAIMS.get()) {
            return false;
        }
        Long2LongMap answers = ANSWERS.computeIfAbsent(server, l -> new Long2LongOpenHashMap());
        long chunk = ChunkPos.asLong(pos), now = server.getGameTime(), answer = answers.getOrDefault(chunk, -1);
        if (answer >> 1 < now) {
            if (answers.size() > MAX_CHUNKS) {
                answers.clear();
            }
            answer = now + KEEP_TICKS << 1 | (ask(server, pos) ? 1 : 0);
            answers.put(chunk, answer);
        }
        return (answer & 1) == 1;
    }

    /** Claims shelter buildings, pets, animals and villagers, but neither players nor monsters nor anything that is shot. */
    public static boolean isSheltered(Entity entity) {
        return !(entity instanceof Player || entity instanceof Enemy || entity instanceof Projectile) && isClaimed(entity.level(), entity.blockPosition());
    }

    private static boolean ask(ServerLevel level, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(pos);
        // Some claim mods only look at explosions that somebody or something caused
        PrimedTnt source = new PrimedTnt(EntityType.TNT, level);
        source.setPos(at);
        Explosion explosion = new Explosion(level, source, null, null, at.x, at.y, at.z, 0, false,
            Explosion.BlockInteraction.DESTROY, ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER, SoundEvents.GENERIC_EXPLODE);
        List<Entity> nobody = new ArrayList<>();
        explosion.getToBlow().add(pos.immutable());
        EventHooks.onExplosionDetonate(level, explosion, nobody, 0);
        return explosion.getToBlow().isEmpty();
    }

    /** Forgets everything, for tests that change claims. */
    public static void forget() {
        ANSWERS.clear();
    }

    private Protection() {
    }
}
