package icbm.evo.explosive;

import com.mojang.serialization.Codec;
import icbm.evo.ICBMConfig;
import icbm.evo.blast.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;
import net.neoforged.neoforge.common.NeoForge;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/** Every explosive in the mod. Each has a block, a missile, a minecart and a bomblet. Tier one also has grenades. */
public enum Explosive implements StringRepresentable {
    CONDENSED("condensed", Tier.ONE, Fuse.of(0, 100, 100), c -> new BlastTNT(c, ICBMConfig.CONDENSED_SIZE.get()).damage(ICBMConfig.CONDENSED_DAMAGE.get())),
    SHRAPNEL("shrapnel", Tier.ONE, Fuse.DEFAULT, c -> new BlastShrapnel(c, BlastShrapnel.Kind.SHRAPNEL)),
    INCENDIARY("incendiary", Tier.ONE, Fuse.DEFAULT, c -> new BlastFire(c, ICBMConfig.INCENDIARY_SIZE.get())),
    DEBILITATION("debilitation", Tier.ONE, Fuse.DEFAULT, c -> new BlastGas(c, BlastGas.Kind.DEBILITATION)),
    CHEMICAL("chemical", Tier.ONE, Fuse.DEFAULT, c -> new BlastGas(c, BlastGas.Kind.CHEMICAL)),
    ANVIL("anvil", Tier.ONE, Fuse.DEFAULT, c -> new BlastShrapnel(c, BlastShrapnel.Kind.ANVIL)),
    REPULSIVE("repulsive", Tier.ONE, Fuse.of(120, 120, 120), c -> new BlastTNT(c, ICBMConfig.REPULSIVE_SIZE.get()).push(BlastTNT.Push.REPEL)),
    ATTRACTIVE("attractive", Tier.ONE, Fuse.of(120, 120, 120), c -> new BlastTNT(c, ICBMConfig.ATTRACTIVE_SIZE.get()).push(BlastTNT.Push.ATTRACT)),
    COLORS("colors", Tier.ONE, Fuse.DEFAULT, c -> new BlastGas(c, BlastGas.Kind.COLORS)),
    SMOKE("smoke", Tier.ONE, Fuse.DEFAULT, BlastSmoke::new),

    FRAGMENTATION("fragmentation", Tier.TWO, Fuse.DEFAULT, c -> new BlastShrapnel(c, BlastShrapnel.Kind.EXPLOSIVE)),
    CONTAGIOUS("contagious", Tier.TWO, Fuse.DEFAULT, c -> new BlastGas(c, BlastGas.Kind.CONTAGIOUS)),
    SONIC("sonic", Tier.TWO, Fuse.DEFAULT, BlastSonic::new),
    BREACHING("breaching", Tier.TWO, Fuse.of(0, 0, 0), BlastBreach::new),
    THERMOBARIC("thermobaric", Tier.TWO, Fuse.DEFAULT, c -> new BlastNuclear(c, false)),

    NUCLEAR("nuclear", Tier.THREE, Fuse.DEFAULT, c -> new BlastNuclear(c, true)),
    EMP("emp", Tier.THREE, Fuse.DEFAULT, c -> new BlastEmp(c, ICBMConfig.EMP_SIZE.get())),
    EXOTHERMIC("exothermic", Tier.THREE, Fuse.DEFAULT, BlastExothermic::new),
    ENDOTHERMIC("endothermic", Tier.THREE, Fuse.DEFAULT, BlastEndothermic::new),
    ANTIGRAVITATIONAL("antigravitational", Tier.THREE, Fuse.DEFAULT, BlastAntiGravity::new),
    ENDER("ender", Tier.THREE, Fuse.DEFAULT, BlastEnder::new),

    ANTIMATTER("antimatter", Tier.FOUR, Fuse.of(300, 300, 300), BlastAntimatter::new),
    REDMATTER("redmatter", Tier.FOUR, Fuse.DEFAULT, BlastRedmatter::new);

    /** Ticks from being lit until the bang. */
    public record Fuse(int block, int cart, int grenade) {
        static final Fuse DEFAULT = of(100, 100, 100);

        static Fuse of(int block, int cart, int grenade) {
            return new Fuse(block, cart, grenade);
        }
    }

    public static final Codec<Explosive> CODEC = StringRepresentable.fromEnum(Explosive::values);
    public static final List<Explosive> WITH_GRENADE = Arrays.stream(values()).filter(e -> e.tier == Tier.ONE).toList();

    private final String name;
    private final Tier tier;
    private final Fuse fuse;
    private final Function<BlastContext, Blast> factory;

    Explosive(String name, Tier tier, Fuse fuse, Function<BlastContext, Blast> factory) {
        this.name = name;
        this.tier = tier;
        this.fuse = fuse;
        this.factory = factory;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Tier getTier() {
        return tier;
    }

    public Fuse getFuse() {
        return fuse;
    }

    /** Burns with lava sparks while the fuse runs. */
    public boolean hasFieryFuse() {
        return this == INCENDIARY || this == EXOTHERMIC;
    }

    public MutableComponent getInfo() {
        return Component.translatable("explosive.icbm_evo." + name + ".info");
    }

    public Blast createBlast(BlastContext context) {
        Blast blast = factory.apply(context);
        blast.type = this;
        return blast;
    }

    /** Sets the explosive off. Returns false if something blocked it. */
    public boolean detonate(BlastContext context) {
        if (NeoForge.EVENT_BUS.post(new BlastEvent(this, context)).isCanceled()) {
            return false;
        }
        createBlast(context).detonate();
        return true;
    }

    @Nullable
    public static Explosive byName(String name) {
        for (Explosive explosive : values()) {
            if (explosive.name.equals(name)) {
                return explosive;
            }
        }
        return null;
    }
}
