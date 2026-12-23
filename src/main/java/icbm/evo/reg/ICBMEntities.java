package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import icbm.evo.entity.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ICBMEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ICBMEvo.MOD_ID);
    private static final int FAR = 32;

    public static final DeferredHolder<EntityType<?>, EntityType<BlastEntity>> BLAST = register("blast", BlastEntity::new, 0.98F, 7, 5);
    public static final DeferredHolder<EntityType<?>, EntityType<RedmatterEntity>> REDMATTER = register("redmatter", RedmatterEntity::new, 0.98F, FAR, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<LightBeamEntity>> LIGHT_BEAM = register("light_beam", LightBeamEntity::new, 1, 16, 5);
    public static final DeferredHolder<EntityType<?>, EntityType<SmokeEntity>> SMOKE = register("smoke", SmokeEntity::new, 1, 7, 15);
    public static final DeferredHolder<EntityType<?>, EntityType<FragmentEntity>> FRAGMENT = register("fragment", FragmentEntity::new, 0.5F, 4, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<FlyingBlockEntity>> FLYING_BLOCK = register("flying_block", FlyingBlockEntity::new, 0.98F, 8, 1);

    public static final DeferredHolder<EntityType<?>, EntityType<PrimedExplosiveEntity>> PRIMED_EXPLOSIVE = register("primed_explosive", PrimedExplosiveEntity::new, 0.98F, 8, 5);
    public static final DeferredHolder<EntityType<?>, EntityType<GrenadeEntity>> GRENADE = register("grenade", GrenadeEntity::new, 0.25F, 4, 5);
    public static final DeferredHolder<EntityType<?>, EntityType<BombCartEntity>> BOMB_CART = ENTITIES.register("bomb_cart", () ->
        EntityType.Builder.<BombCartEntity>of(BombCartEntity::new, MobCategory.MISC).sized(0.98F, 0.7F).passengerAttachments(0.1875F)
            .clientTrackingRange(8).build("bomb_cart"));
    public static final DeferredHolder<EntityType<?>, EntityType<PlayerSeatEntity>> MISSILE_SEAT = register("missile_seat", PlayerSeatEntity::new, 0.5F, 4, 2);

    public static final DeferredHolder<EntityType<?>, EntityType<ExplosiveMissileEntity>> EXPLOSIVE_MISSILE = register("explosive_missile", ExplosiveMissileEntity::new, 0.5F, FAR, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<SamMissileEntity>> SAM_MISSILE = register("surface_to_air_missile", SamMissileEntity::new, 0.5F, FAR, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<ClusterMissileEntity>> CLUSTER_MISSILE = register("cluster_missile", ClusterMissileEntity::new, 0.5F, FAR, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<HeldItemMissileEntity>> HELD_ITEM_MISSILE = register("held_item_missile", HeldItemMissileEntity::new, 0.5F, FAR, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<BombletEntity>> BOMBLET = register("bomblet", BombletEntity::new, 0.25F, FAR, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<ParachuteEntity>> PARACHUTE = register("parachute", ParachuteEntity::new, 0.5F, FAR, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<BalloonEntity>> BALLOON = register("balloon", BalloonEntity::new, 0.5F, FAR, 1);

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(String name, EntityType.EntityFactory<T> factory, float size, int chunks, int interval) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC).sized(size, size)
            .clientTrackingRange(chunks).updateInterval(interval).fireImmune().build(name));
    }

    private ICBMEntities() {
    }
}
