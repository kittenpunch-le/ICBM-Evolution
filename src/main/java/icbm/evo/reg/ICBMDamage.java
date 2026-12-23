package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** Damage types live in data/icbm_evo/damage_type. These are the keys to look them up. */
public final class ICBMDamage {
    public static final ResourceKey<DamageType>
        CHEMICAL = key("chemical"),
        CONTAGIOUS = key("contagious"),
        REDMATTER = key("redmatter"),
        SPIKES = key("spikes"),
        PROJECTILE = key("projectile"),
        FRAGMENT = key("fragment"),
        MISSILE = key("missile"),
        BOMBLET = key("bomblet"),
        RADIOACTIVE = key("radioactive_block");

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ICBMEvo.id(name));
    }

    public static DamageSource of(Level level, ResourceKey<DamageType> type) {
        return of(level, type, null, null);
    }

    public static DamageSource of(Level level, ResourceKey<DamageType> type, @Nullable Entity direct, @Nullable Entity cause) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, cause);
    }

    private ICBMDamage() {
    }
}
