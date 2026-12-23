package icbm.evo.blast;

import icbm.evo.ICBMConfig;
import icbm.evo.explosive.BlastContext;
import icbm.evo.network.BlastEffectPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/** Sucks things in and drops them at the stored coordinates, or somewhere random if there are none. */
public class BlastEnder extends TickingBlast {
    private static final int DURATION = 20 * 8;

    private Vec3 destination;

    public BlastEnder(BlastContext context) {
        super(context, ICBMConfig.ENDER_SIZE.get());
        if (context.target() != null) {
            destination = context.target().pos();
        }
    }

    @Override
    protected boolean tick() {
        if (age % 4 == 0) {
            float shrink = radius * (1 - age / (float) DURATION);
            if (shrink > 1) {
                BlastEffectPayload.send(level, BlastEffectPayload.Kind.ENDER, pos, shrink);
            }
        }
        boolean flashed = false;
        for (Entity entity : entitiesWithin(radius)) {
            if (entity.isSpectator()) {
                continue;
            }
            double dx = entity.getX() - x, dy = entity.getY() - y, dz = entity.getZ() - z;
            double rx = dx < 0 ? -radius : radius, ry = dy > 0 ? -radius : radius, rz = dz < 0 ? -radius : radius;
            push(entity, new Vec3(-(rx - dx) * Math.abs(dx) * 0.0006, (ry - dy) * Math.abs(dy) * 0.0011, -(rz - dz) * Math.abs(dz) * 0.0006));
            if (entity.distanceToSqr(pos) < 16) {
                if (!flashed && age % 5 == 0) {
                    flashed = true;
                    particles(ParticleTypes.EXPLOSION_EMITTER, entity.getX(), entity.getY(), entity.getZ(), 1, 0, 0);
                }
                teleport(entity);
            }
        }
        if (age % 10 == 0) {
            level.playSound(null, x, y, z, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 2, random.nextFloat() * 0.4F + 0.8F);
        }
        return age > DURATION;
    }

    private void teleport(Entity entity) {
        ServerLevel target = level;
        if (context.target() != null && context.target().dimension().isPresent()) {
            ServerLevel stored = level.getServer().getLevel(context.target().dimension().get());
            if (stored != null) {
                target = stored;
            }
        }
        if (destination == null) {
            int tx = random.nextInt(300) - 150 + blockPos.getX();
            int tz = random.nextInt(300) - 150 + blockPos.getZ();
            level.getChunk(tx >> 4, tz >> 4);
            destination = Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(tx, 0, tz)));
        }
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1, 1);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.fallDistance = 0;
        entity.teleportTo(target, destination.x, destination.y, destination.z, Set.of(), entity.getYRot(), entity.getXRot());
    }

    @Override
    protected void onFinish() {
        for (int i = 0; i < 8; i++) {
            EnderMan enderman = EntityType.ENDERMAN.create(level);
            if (enderman != null) {
                enderman.moveTo(x, y, z, random.nextFloat() * 360, 0);
                level.addFreshEntity(enderman);
            }
        }
    }

    @Override
    public void save(CompoundTag tag) {
        super.save(tag);
        icbm.evo.util.VecCodecs.put(tag, "destination", destination);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        destination = icbm.evo.util.VecCodecs.get(tag, "destination");
    }
}
