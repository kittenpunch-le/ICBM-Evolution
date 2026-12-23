package icbm.evo.blast;

import icbm.evo.ICBMConfig;
import icbm.evo.entity.FragmentEntity;
import icbm.evo.explosive.BlastContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Throws fragments, exploding fragments or anvils in all directions. */
public class BlastShrapnel extends Blast {
    public enum Kind {SHRAPNEL, EXPLOSIVE, ANVIL}

    private final Kind kind;

    public BlastShrapnel(BlastContext context, Kind kind) {
        super(context, switch (kind) {
            case SHRAPNEL -> ICBMConfig.SHRAPNEL_COUNT.get();
            case EXPLOSIVE -> ICBMConfig.FRAGMENT_COUNT.get();
            case ANVIL -> ICBMConfig.ANVIL_COUNT.get();
        });
        this.kind = kind;
    }

    @Override
    public void detonate() {
        particles(ParticleTypes.EXPLOSION, x, y + 0.5, z, 1, 0, 0);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4, randomPitch());
        int count = (int) radius;
        float step = 360F / count;
        for (int i = 0; i < count; i++) {
            float yaw = step * i * Mth.DEG_TO_RAD;
            for (int j = 0; j < count; j++) {
                float pitch = step * j * Mth.DEG_TO_RAD;
                FragmentEntity fragment = FragmentEntity.create(level, kind);
                fragment.setOwner(owner());
                fragment.moveTo(x, y + 0.5, z, 0, 0);
                double vx = -Mth.sin(yaw) * Mth.cos(pitch) * random.nextFloat();
                double vy = -Mth.sin(pitch) * random.nextFloat();
                double vz = Mth.cos(yaw) * Mth.cos(pitch) * random.nextFloat();
                fragment.shoot(vx, vy, vz, 0.5F + 0.7F * random.nextFloat(), 1);
                level.addFreshEntity(fragment);
            }
        }
    }
}
