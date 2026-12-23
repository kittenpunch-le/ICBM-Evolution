package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ICBMParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ICBMEvo.MOD_ID);

    /** Long lived coloured cloud. Colour, size and age are set by whoever spawns it on the client. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SMOKE = PARTICLES.register("smoke", () -> new SimpleParticleType(true));

    private ICBMParticles() {
    }
}
