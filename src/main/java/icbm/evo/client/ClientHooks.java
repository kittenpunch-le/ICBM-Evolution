package icbm.evo.client;

import icbm.evo.ICBMConfig;
import icbm.evo.client.effect.CloudParticle;
import icbm.evo.client.effect.MissileSound;
import icbm.evo.client.effect.RedmatterSound;
import icbm.evo.entity.MissileEntity;
import icbm.evo.entity.RedmatterEntity;
import icbm.evo.entity.SamMissileEntity;
import icbm.evo.network.BlastEffectPayload;
import icbm.evo.network.GasPayload;
import icbm.evo.reg.ICBMParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/** What common code calls on the client. Nothing here may be touched on a server. */
public final class ClientHooks {
    private static final int WHITE = 0xFFFFFF, SAM_SMOKE = 0xFF8080;
    private static final int TRAIL_PARTICLES = 10, TRAIL_LIFE = 100, PAD_LIFE = 180;
    /** Gas starts to thin out this far from the middle. */
    private static final int DENSE_GAS = 1000;
    private static final Map<MissileEntity, MissileSound> SOUNDS = new WeakHashMap<>();

    private static final Map<RedmatterEntity, RedmatterSound> HOLES = new WeakHashMap<>();

    /** Particles made here ignore how far away they are, clouds need to be seen from afar. */
    @Nullable
    private static CloudParticle spawn(double x, double y, double z, double xd, double yd, double zd) {
        return Minecraft.getInstance().particleEngine.createParticle(ICBMParticles.SMOKE.get(), x, y, z, xd, yd, zd) instanceof CloudParticle cloud ? cloud : null;
    }

    public static void tickMissile(MissileEntity missile) {
        RandomSource random = missile.getRandom();
        switch (missile.getEngine()) {
            case WARMUP -> {
                if (ICBMConfig.LAUNCH_SMOKE.get()) {
                    for (int i = 0; i < TRAIL_PARTICLES; i++) {
                        CloudParticle smoke = spawn(missile.getX(), missile.getY() - 1.2, missile.getZ(),
                            (random.nextFloat() - random.nextFloat()) * 0.3, -1 + random.nextFloat() * 0.5, (random.nextFloat() - random.nextFloat()) * 0.3);
                        if (smoke != null) {
                            smoke.look(WHITE, 1 + 2 * random.nextFloat(), PAD_LIFE);
                        }
                    }
                }
            }
            case BURNING -> {
                if (ICBMConfig.ENGINE_SMOKE.get()) {
                    Vec3 back = missile.getHeading().scale(-1.2), motion = missile.getDeltaMovement();
                    float size = (float) Math.max(1, 6 / (1 + Math.max(0, missile.getY()) / 100));
                    for (int i = 0; i < TRAIL_PARTICLES; i++) {
                        // Spread along the way of this tick, or a fast missile leaves a dotted line
                        Vec3 at = missile.position().add(back).subtract(motion.scale(i / (double) TRAIL_PARTICLES));
                        CloudParticle smoke = spawn(at.x, at.y, at.z, -motion.x * 0.5, -motion.y * 0.5, -motion.z * 0.5);
                        if (smoke != null) {
                            smoke.look(missile instanceof SamMissileEntity ? SAM_SMOKE : WHITE, size, TRAIL_LIFE).motion(0.8F, 0.002F);
                        }
                    }
                }
                MissileSound sound = SOUNDS.get(missile);
                if (sound == null || sound.isStopped()) {
                    sound = new MissileSound(missile);
                    SOUNDS.put(missile, sound);
                    Minecraft.getInstance().getSoundManager().play(sound);
                }
            }
            case OFF -> {
            }
        }
    }

    public static void tickRedmatter(RedmatterEntity redmatter) {
        RedmatterSound sound = HOLES.get(redmatter);
        if (redmatter.isAudible() && (sound == null || sound.isStopped())) {
            sound = new RedmatterSound(redmatter);
            HOLES.put(redmatter, sound);
            Minecraft.getInstance().getSoundManager().play(sound);
        }
    }

    public static void showBlastEffect(BlastEffectPayload effect) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        switch (effect.kind()) {
            case MUSHROOM_CLOUD -> showMushroomCloud(level.random, effect.pos());
            case EMP -> showEmp(level, effect.pos(), effect.radius());
            case ENDER -> showEnder(level, effect.pos(), effect.radius());
        }
    }

    private static void showMushroomCloud(RandomSource random, Vec3 center) {
        for (int y = 0; y < 26; y++) {
            int radius = y < 8 ? Mth.clamp((8 - y) * 2, 4, 10) : y > 15 ? Mth.clamp((y - 15) * 2, 5, 15) : 4;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    double distance = Math.sqrt(x * x + z * z);
                    if (distance < radius && distance > radius - 3) {
                        CloudParticle smoke = spawn(center.x + (x + random.nextFloat() - 0.5) * 2, center.y + (y - 2 + random.nextFloat() - 0.5) * 2, center.z + (z + random.nextFloat() - 0.5) * 2,
                            (random.nextFloat() - 0.5) * 0.04, (random.nextFloat() - 0.5) * 0.04, (random.nextFloat() - 0.5) * 0.04);
                        if (smoke != null) {
                            // Glows from inside at the foot and under the cap
                            boolean fire = y < 4 || y > 15 && y < 19;
                            smoke.look(fire ? 0xFFA040 : 0xC8B8A8, 12, 200 + random.nextInt(160)).motion(0.98F, 0.0005F).ghost();
                        }
                    }
                }
            }
        }
        for (int i = 0; i < 360; i++) {
            double angle = Math.toRadians(i), speed = 1.2 + random.nextFloat() * 0.3;
            CloudParticle smoke = spawn(center.x + Math.sin(angle) * 4, center.y + 1, center.z + Math.cos(angle) * 4, Math.sin(angle) * speed, 0, Math.cos(angle) * speed);
            if (smoke != null) {
                smoke.look(WHITE, 8, 120 + random.nextInt(40)).motion(0.97F, 0.0002F).ghost();
            }
        }
    }

    /** A flat ring of smoke that shows how far it reached. */
    private static void showEmp(ClientLevel level, Vec3 center, float radius) {
        int count = Mth.clamp((int) (radius * radius), 100, 4000);
        for (int i = 0; i < count; i++) {
            double angle = level.random.nextFloat() * Math.PI * 2, distance = radius * Math.sqrt(level.random.nextFloat());
            level.addAlwaysVisibleParticle(i % 4 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.LARGE_SMOKE, true,
                center.x + Math.sin(angle) * distance, center.y, center.z + Math.cos(angle) * distance, 0, 0, 0);
        }
    }

    private static void showEnder(ClientLevel level, Vec3 center, float radius) {
        int count = Mth.clamp((int) (radius * radius * 8), 50, 1500);
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3 at = center.add(way.scale(radius));
            level.addAlwaysVisibleParticle(ParticleTypes.PORTAL, true, at.x, at.y, at.z,
                (random.nextFloat() - 0.5) * 2, (random.nextFloat() - 0.5) * 2, (random.nextFloat() - 0.5) * 2);
        }
    }

    public static void showGas(GasPayload gas) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        RandomSource random = level.random;
        int count = gas.blocks().size();
        float density = count <= DENSE_GAS ? 1 : Math.max(0.4F, DENSE_GAS / (float) count);
        for (Iterator<Long> blocks = gas.blocks().iterator(); blocks.hasNext(); ) {
            long packed = blocks.next();
            if (random.nextFloat() > density) {
                continue;
            }
            CloudParticle cloud = spawn(BlockPos.getX(packed) + random.nextFloat(), BlockPos.getY(packed) + random.nextFloat(), BlockPos.getZ(packed) + random.nextFloat(),
                (random.nextFloat() - 0.5) / 2, -0.1, (random.nextFloat() - 0.5) / 2);
            if (cloud != null) {
                int color = gas.color() == -1 ? Mth.hsvToRgb(random.nextFloat(), 0.9F, 0.95F) : gas.color();
                cloud.look(color, 7, gas.life()).motion(0.9F, -0.0005F);
            }
        }
    }

    private ClientHooks() {
    }
}
