package icbm.evo.reg;

import icbm.evo.ICBMConstants;
import icbm.evo.content.entity.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Entity types, ported from icbm.classic.content.reg.EntityReg (1.12).
 * Names kept 1:1 with the original. Sizes approximate the 1.12 hitboxes.
 */
public final class ICBMEntities
{
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, ICBMConstants.MODID);

    private static <T extends net.minecraft.world.entity.Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(
            String name, EntityType.Builder<T> builder)
    {
        return ENTITY_TYPES.register(name, () -> builder.build(name));
    }

    // ---- explosive block entities ----
    public static final DeferredHolder<EntityType<?>, EntityType<EntityFlyingBlock>> BLOCK_GRAVITY =
            register("block_gravity", EntityType.Builder.<EntityFlyingBlock>of(EntityFlyingBlock::new, MobCategory.MISC).sized(0.98F, 0.98F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityFragments>> BLOCK_FRAGMENT =
            register("block_fragment", EntityType.Builder.<EntityFragments>of(EntityFragments::new, MobCategory.MISC).sized(0.5F, 0.5F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityExplosive>> BLOCK_EXPLOSIVE =
            register("block_explosive", EntityType.Builder.<EntityExplosive>of(EntityExplosive::new, MobCategory.MISC).sized(0.98F, 0.98F));

    // ---- missiles ----
    public static final DeferredHolder<EntityType<?>, EntityType<EntityExplosiveMissile>> MISSILE_EXPLOSIVE =
            register("missile_explosive", EntityType.Builder.<EntityExplosiveMissile>of(EntityExplosiveMissile::new, MobCategory.MISC).sized(0.98F, 0.98F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityMissileActionable>> MISSILE_GENERIC =
            register("missile_generic", EntityType.Builder.<EntityMissileActionable>of(EntityMissileActionable::new, MobCategory.MISC).sized(0.98F, 0.98F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntitySurfaceToAirMissile>> MISSILE_SAM =
            register("missile_sam", EntityType.Builder.<EntitySurfaceToAirMissile>of(EntitySurfaceToAirMissile::new, MobCategory.MISC).sized(0.98F, 0.98F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityHeldItemMissile>> MISSILE_HELD_ITEM =
            register("missile_held_item", EntityType.Builder.<EntityHeldItemMissile>of(EntityHeldItemMissile::new, MobCategory.MISC).sized(0.98F, 0.98F));

    // ---- effects & misc ----
    public static final DeferredHolder<EntityType<?>, EntityType<EntityExplosion>> EXPLOSION =
            register("explosion", EntityType.Builder.<EntityExplosion>of(EntityExplosion::new, MobCategory.MISC).sized(1.0F, 1.0F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityLightBeam>> BEAM =
            register("beam", EntityType.Builder.<EntityLightBeam>of(EntityLightBeam::new, MobCategory.MISC).sized(0.5F, 0.5F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityGrenade>> GRENADE =
            register("grenade", EntityType.Builder.<EntityGrenade>of(EntityGrenade::new, MobCategory.MISC).sized(0.25F, 0.25F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityBombCart>> BOMB_CART =
            register("bomb_cart", EntityType.Builder.<EntityBombCart>of(EntityBombCart::new, MobCategory.MISC).sized(0.98F, 0.8F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityPlayerSeat>> MISSILE_SEAT =
            register("missile_seat", EntityType.Builder.<EntityPlayerSeat>of(EntityPlayerSeat::new, MobCategory.MISC).sized(0.98F, 0.8F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityRedmatter>> REDMATTER =
            register("redmatter", EntityType.Builder.<EntityRedmatter>of(EntityRedmatter::new, MobCategory.MISC).sized(0.98F, 0.98F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntitySmoke>> SMOKE =
            register("smoke", EntityType.Builder.<EntitySmoke>of(EntitySmoke::new, MobCategory.MISC).sized(1.0F, 1.0F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityBombDroplet>> BOMB_DROPLET =
            register("bomb_droplet", EntityType.Builder.<EntityBombDroplet>of(EntityBombDroplet::new, MobCategory.MISC).sized(0.25F, 0.25F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityParachute>> PARACHUTE =
            register("parachute", EntityType.Builder.<EntityParachute>of(EntityParachute::new, MobCategory.MISC).sized(0.98F, 0.98F));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityBalloon>> BALLOON =
            register("balloon", EntityType.Builder.<EntityBalloon>of(EntityBalloon::new, MobCategory.MISC).sized(0.98F, 0.98F));

    private ICBMEntities()
    {
    }
}