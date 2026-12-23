package icbm.evo.client.effect;

import icbm.evo.entity.MissileEntity;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** Roar of the engine. Follows the missile until it is gone or out of fuel. */
public class MissileSound extends AbstractTickableSoundInstance {
    private static final int FADE_IN = 40;

    private final MissileEntity missile;
    private int ticks;

    public MissileSound(MissileEntity missile) {
        super(ICBMSounds.MISSILE_ENGINE.get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.missile = missile;
        looping = true;
        delay = 0;
        volume = 0.05F;
        pitch = 0.7F * (0.9F + random.nextFloat() * 0.2F);
        x = missile.getX();
        y = missile.getY();
        z = missile.getZ();
    }

    @Override
    public void tick() {
        if (missile.isRemoved() || missile.getEngine() != MissileEntity.Engine.BURNING) {
            stop();
            return;
        }
        x = missile.getX();
        y = missile.getY();
        z = missile.getZ();
        volume = Math.min(1, ++ticks / (float) FADE_IN);
    }

}
