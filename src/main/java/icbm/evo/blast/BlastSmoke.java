package icbm.evo.blast;

import icbm.evo.explosive.BlastContext;
import icbm.evo.entity.SmokeEntity;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Marks a spot with rising smoke. Does no harm. */
public class BlastSmoke extends Blast {
    public BlastSmoke(BlastContext context) {
        super(context, 3);
    }

    @Override
    public void detonate() {
        SmokeEntity smoke = new SmokeEntity(ICBMEntities.SMOKE.get(), level);
        smoke.setPos(pos);
        smoke.setTicksToLive(Math.round(100 * context.scale()));
        level.addFreshEntity(smoke);
        level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 2, randomPitch());
    }
}
