package icbm.evo.blast;

/**
 * Warhead (explosive) types, ported from icbm.classic.api.refs.ICBMExplosives (1.12).
 * Each type carries a tier, a base blast radius, a base energy, and a special effect.
 *
 * <p>Radius/energy values are tuned for 1.21 block resistances (which are ~3x the 1.12
 * values); {@link ExplosionEngine} scales resistance consumption accordingly so the
 * destruction feel matches the original mod.</p>
 */
public enum WarheadType
{
    // ---- Tier 1 ----
    CONDENSED(Tier.ONE, 3.0D, 6.0F, Effect.PLAIN),
    SHRAPNEL(Tier.ONE, 3.0D, 5.0F, Effect.SHRAPNEL),
    INCENDIARY(Tier.ONE, 2.5D, 5.0F, Effect.FIRE),
    DEBILITATION(Tier.ONE, 2.5D, 4.0F, Effect.DEBILITATION),
    CHEMICAL(Tier.ONE, 2.5D, 4.0F, Effect.CHEMICAL),
    ANVIL(Tier.ONE, 2.5D, 5.0F, Effect.ANVIL),
    REPULSIVE(Tier.ONE, 3.0D, 4.0F, Effect.REPULSIVE),
    ATTRACTIVE(Tier.ONE, 3.0D, 4.0F, Effect.ATTRACTIVE),
    COLOR(Tier.ONE, 2.5D, 3.0F, Effect.COLOR),
    SMOKE(Tier.ONE, 3.0D, 3.0F, Effect.SMOKE),

    // ---- Tier 2 ----
    FRAGMENTATION(Tier.TWO, 3.5D, 7.0F, Effect.FRAGMENTATION),
    CONTAGIOUS(Tier.TWO, 2.5D, 4.0F, Effect.CONTAGIOUS),
    SONIC(Tier.TWO, 4.0D, 4.0F, Effect.SONIC),
    BREACHING(Tier.TWO, 3.0D, 12.0F, Effect.BREACHING),
    THERMOBARIC(Tier.TWO, 4.5D, 8.0F, Effect.THERMOBARIC),
    CLUSTER(Tier.TWO, 3.0D, 5.0F, Effect.CLUSTER),

    // ---- Tier 3 ----
    NUCLEAR(Tier.THREE, 14.0D, 40.0F, Effect.NUCLEAR),
    EMP(Tier.THREE, 8.0D, 0.0F, Effect.EMP),
    EXOTHERMIC(Tier.THREE, 3.5D, 6.0F, Effect.EXOTHERMIC),
    ENDOTHERMIC(Tier.THREE, 3.5D, 5.0F, Effect.ENDOTHERMIC),
    ANTIGRAVITATIONAL(Tier.THREE, 3.5D, 4.0F, Effect.ANTIGRAVITATIONAL),
    ENDER(Tier.THREE, 3.0D, 5.0F, Effect.ENDER),
    MUTATION(Tier.THREE, 3.0D, 3.0F, Effect.MUTATION),
    ROT(Tier.THREE, 3.0D, 3.0F, Effect.ROT),

    // ---- Tier 4 ----
    ANTIMATTER(Tier.FOUR, 18.0D, 60.0F, Effect.ANTIMATTER),
    REDMATTER(Tier.FOUR, 9.0D, 25.0F, Effect.REDMATTER);

    /** Power-of-two style tiers, mirroring the original EnumTier. */
    public enum Tier
    {
        ONE(1), TWO(2), THREE(3), FOUR(4);

        private final int value;

        Tier(int value)
        {
            this.value = value;
        }

        public int getValue()
        {
            return value;
        }
    }

    /** Special post-blast behaviour. PLAIN does destruction + damage only. */
    public enum Effect
    {
        PLAIN, SHRAPNEL, FRAGMENTATION, FIRE, DEBILITATION, CHEMICAL, ANVIL,
        REPULSIVE, ATTRACTIVE, COLOR, SMOKE, CONTAGIOUS, SONIC, BREACHING,
        THERMOBARIC, CLUSTER, NUCLEAR, EMP, EXOTHERMIC, ENDOTHERMIC,
        ANTIGRAVITATIONAL, ENDER, MUTATION, ROT, ANTIMATTER, REDMATTER
    }

    private final Tier tier;
    private final double radius;
    private final float power;
    private final Effect effect;

    WarheadType(Tier tier, double radius, float power, Effect effect)
    {
        this.tier = tier;
        this.radius = radius;
        this.power = power;
        this.effect = effect;
    }

    public Tier getTier()
    {
        return tier;
    }

    /** Base blast radius in blocks (before the missile's size scaling). */
    public double getRadius()
    {
        return radius;
    }

    /** Base blast energy (before the missile's size scaling). */
    public float getPower()
    {
        return power;
    }

    public Effect getEffect()
    {
        return effect;
    }

    /** Lower-case name used for NBT / lang keys, e.g. {@code "thermobaric"}. */
    public String getRegistryName()
    {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}