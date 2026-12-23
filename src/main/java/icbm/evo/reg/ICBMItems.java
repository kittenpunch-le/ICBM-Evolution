package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import icbm.evo.explosive.Explosive;
import icbm.evo.item.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

public final class ICBMItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ICBMEvo.MOD_ID);

    // ---- explosives
    public static final Map<Explosive, DeferredItem<ExplosiveBlockItem>> EXPLOSIVES = each("_explosives", List.of(Explosive.values()),
        (e, p) -> new ExplosiveBlockItem(ICBMBlocks.EXPLOSIVES.get(e).get(), e, p));
    public static final Map<Explosive, DeferredItem<ExplosiveMissileItem>> MISSILES = each("_missile", List.of(Explosive.values()), ExplosiveMissileItem::new);
    public static final Map<Explosive, DeferredItem<GrenadeItem>> GRENADES = each("_grenade", Explosive.WITH_GRENADE, GrenadeItem::new);
    public static final Map<Explosive, DeferredItem<BombCartItem>> CARTS = each("_minecart", List.of(Explosive.values()), BombCartItem::new);
    public static final Map<Explosive, DeferredItem<BombletItem>> BOMBLETS = each("_bomblet", List.of(Explosive.values()), BombletItem::new);

    // ---- special missiles and cargo
    public static final DeferredItem<SamMissileItem> SAM_MISSILE = item("surface_to_air_missile", SamMissileItem::new);
    public static final DeferredItem<ClusterMissileItem> CLUSTER_MISSILE = item("cluster_missile", ClusterMissileItem::new);
    public static final DeferredItem<HeldItemMissileItem> HELD_ITEM_MISSILE = item("held_item_missile", HeldItemMissileItem::new);
    public static final DeferredItem<CargoItem> PARACHUTE = item("parachute", p -> new CargoItem(CargoItem.Kind.PARACHUTE, p));
    public static final DeferredItem<CargoItem> BALLOON = item("balloon", p -> new CargoItem(CargoItem.Kind.BALLOON, p));

    // ---- tools
    public static final DeferredItem<AntidoteItem> ANTIDOTE = item("antidote", AntidoteItem::new);
    public static final DeferredItem<DefuserItem> DEFUSER = item("defuser", DefuserItem::new);
    public static final DeferredItem<RadarGunItem> RADAR_GUN = item("radar_gun", RadarGunItem::new);
    public static final DeferredItem<RemoteDetonatorItem> REMOTE_DETONATOR = item("remote_detonator", RemoteDetonatorItem::new);
    public static final DeferredItem<LaserDetonatorItem> LASER_DETONATOR = item("laser_detonator", LaserDetonatorItem::new);
    public static final DeferredItem<RocketLauncherItem> ROCKET_LAUNCHER = item("rocket_launcher", p -> new RocketLauncherItem(false, p));
    public static final DeferredItem<RocketLauncherItem> BALLISTIC_LAUNCHER = item("ballistic_launcher", p -> new RocketLauncherItem(true, p));
    public static final DeferredItem<BatteryItem> BATTERY = item("battery", BatteryItem::new);

    // ---- materials
    public static final List<DeferredItem<Item>> MATERIALS = List.of(
        ITEMS.registerSimpleItem("missile_module", new Item.Properties().stacksTo(1)), simple("empty_bomblet"), simple("poison_powder"), simple("sulfur_dust"), simple("saltpeter"), simple("saltpeter_ball"),
        simple("ingot_steel"), simple("ingot_copper"), simple("clump_steel"), simple("plate_steel"), simple("plate_iron"),
        simple("circuit_basic"), simple("circuit_advanced"), simple("circuit_elite"), simple("wire_copper"), simple("wire_gold"));

    /** One of the materials by its name. */
    public static Item get(String material) {
        return MATERIALS.stream().filter(item -> item.getId().getPath().equals(material)).findFirst().orElseThrow().get();
    }

    // ---- blocks
    public static final List<DeferredItem<BlockItem>> MACHINES = List.of(
        block(ICBMBlocks.LAUNCHER_BASE), block(ICBMBlocks.LAUNCHER_SCREEN), block(ICBMBlocks.LAUNCHER_FRAME), block(ICBMBlocks.LAUNCHER_CONNECTOR),
        block(ICBMBlocks.CRUISE_LAUNCHER), block(ICBMBlocks.RADAR_STATION), block(ICBMBlocks.EMP_TOWER), block(ICBMBlocks.EMP_TOWER_EXTENDER));
    public static final List<DeferredItem<BlockItem>> BUILDING = List.of(
        block(ICBMBlocks.CONCRETE), block(ICBMBlocks.CONCRETE_COMPACT), block(ICBMBlocks.CONCRETE_REINFORCED),
        block(ICBMBlocks.REINFORCED_GLASS), block(ICBMBlocks.GLASS_PRESSURE_PLATE), block(ICBMBlocks.GLASS_BUTTON),
        block(ICBMBlocks.SPIKES), block(ICBMBlocks.SPIKES_POISON), block(ICBMBlocks.SPIKES_FIRE),
        block(ICBMBlocks.RADIOACTIVE_DIRT), block(ICBMBlocks.RADIOACTIVE_STONE));

    private static <T extends Item> Map<Explosive, DeferredItem<T>> each(String suffix, Collection<Explosive> explosives, BiFunction<Explosive, Item.Properties, T> factory) {
        Map<Explosive, DeferredItem<T>> items = new EnumMap<>(Explosive.class);
        for (Explosive explosive : explosives) {
            items.put(explosive, item(explosive.getSerializedName() + suffix, p -> factory.apply(explosive, p)));
        }
        return Collections.unmodifiableMap(items);
    }

    private static <T extends Item> DeferredItem<T> item(String name, Function<Item.Properties, T> factory) {
        return ITEMS.registerItem(name, factory);
    }

    private static DeferredItem<Item> simple(String name) {
        return ITEMS.registerSimpleItem(name);
    }

    private static DeferredItem<BlockItem> block(DeferredBlock<?> block) {
        return ITEMS.registerSimpleBlockItem(block);
    }

    private ICBMItems() {
    }
}
