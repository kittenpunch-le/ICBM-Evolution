package icbm.evo.client.effect;

import icbm.evo.entity.RedmatterEntity;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** The moan of a black hole. Follows it, and fades away once it is gone. */
public class RedmatterSound extends AbstractTickableSoundInstance {
    private static final float FADE_IN = 1 / 60F, FADE_OUT = 1 / 30F;

    private final RedmatterEntity redmatter;

    public RedmatterSound(RedmatterEntity redmatter) {
        super(ICBMSounds.REDMATTER.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.redmatter = redmatter;
        looping = true;
        delay = 0;
        volume = 0.01F;
        x = redmatter.getX();
        y = redmatter.getY();
        z = redmatter.getZ();
    }

    @Override
    public void tick() {
        if (redmatter.isRemoved()) {
            volume -= FADE_OUT;
            if (volume <= 0) {
                stop();
            }
            return;
        }
        x = redmatter.getX();
        y = redmatter.getY();
        z = redmatter.getZ();
        volume = Mth.clamp(volume + (redmatter.isAudible() ? FADE_IN : -FADE_OUT), 0.01F, 1);
    }
}
