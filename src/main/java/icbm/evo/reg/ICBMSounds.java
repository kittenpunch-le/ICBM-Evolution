package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ICBMSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ICBMEvo.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent>
        ANTIMATTER = sound("antimatter"),
        BEAM_CHARGING = sound("beamcharging"),
        COLLAPSE = sound("collapse"),
        DEBILITATION = sound("debilitation"),
        EMP = sound("emp"),
        EXPLOSION = sound("explosion"),
        EXPLOSION_FIRE = sound("explosionfire"),
        GAS_LEAK = sound("gasleak"),
        MACHINE_HUM = sound("machinehum"),
        POWER_DOWN = sound("powerdown"),
        REDMATTER = sound("redmatter"),
        REDMATTER_OPEN = sound("redmatter_open"),
        SONICWAVE = sound("sonicwave"),
        MISSILE_LAUNCH = sound("missilelaunch"),
        MISSILE_ENGINE = sound("missileinair"),
        MEEP = sound("meep"),
        RADIOACTIVE_TICK = sound("radioactive_tick");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, SoundEvent::createVariableRangeEvent);
    }

    /** Plays a sound for everyone near the point. Call on the server. */
    public static void play(Level level, double x, double y, double z, DeferredHolder<SoundEvent, SoundEvent> sound, float volume, float pitch) {
        level.playSound(null, x, y, z, sound.get(), SoundSource.BLOCKS, volume, pitch);
    }

    private ICBMSounds() {
    }
}
