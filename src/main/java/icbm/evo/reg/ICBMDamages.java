package icbm.evo.reg;

import icbm.evo.ICBMConstants;
import net.minecraft.world.damagesource.DamageEffects;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Custom damage types, registered on the mod event bus.
 * Mirrors the 1.12 mod's dedicated damage sources (explosion, shrapnel, radiation, ...).
 */
public final class ICBMDamages
{
    public static final DeferredRegister<DamageType> DAMAGE_TYPES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, ICBMConstants.MODID);

    /** Generic ICBM explosion damage (missiles, grenades, warheads). */
    public static final DeferredHolder<DamageType, DamageType> EXPLOSION =
            DAMAGE_TYPES.register("explosion",
                    () -> new DamageType("explosion", DamageScaling.ALWAYS, 0.1F, DamageEffects.HURT));

    /** Shrapnel / fragmentation shard impact damage. */
    public static final DeferredHolder<DamageType, DamageType> SHRAPNEL =
            DAMAGE_TYPES.register("shrapnel",
                    () -> new DamageType("shrapnel", DamageScaling.ALWAYS, 0.1F, DamageEffects.HURT));

    /** Radiation / redmatter lingering damage. */
    public static final DeferredHolder<DamageType, DamageType> RADIATION =
            DAMAGE_TYPES.register("radiation",
                    () -> new DamageType("radiation", DamageScaling.ALWAYS, 0.0F, DamageEffects.HURT));

    private ICBMDamages()
    {
    }
}