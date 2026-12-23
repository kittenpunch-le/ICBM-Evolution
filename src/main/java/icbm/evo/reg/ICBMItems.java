package icbm.evo.reg;

import icbm.evo.ICBMConstants;
import icbm.evo.blast.WarheadType;
import icbm.evo.content.entity.EntityMissileActionable;
import icbm.evo.content.item.DetonatorItem;
import icbm.evo.content.item.GrenadeItem;
import icbm.evo.content.item.MissileItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * All ICBM-Evo items, ported from icbm.classic.content.reg.ItemReg (1.12).
 * IDs use modern snake_case; subtype items (meta values in 1.12) are split
 * into individual items, matching the original texture names.
 */
public final class ICBMItems
{
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ICBMConstants.MODID);

    // ---- explosives & projectiles ----
    public static final DeferredItem<Item> GRENADE = ITEMS.register("grenade",
            () -> new GrenadeItem(WarheadType.CONDENSED, 1.0F, 40, new Item.Properties()));
    public static final DeferredItem<Item> BOMB_CART = ITEMS.register("bomb_cart", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> EXPLOSIVE_MISSILE = ITEMS.register("explosive_missile",
            () -> new MissileItem(WarheadType.CONDENSED, () -> ICBMEntities.MISSILE_EXPLOSIVE.get(), 1.0F,
                    EntityMissileActionable.FlightMode.DIRECT, 100, 1.2D, new Item.Properties()));
    public static final DeferredItem<Item> SURFACE_TO_AIR_MISSILE = ITEMS.register("surface_to_air_missile",
            () -> new MissileItem(WarheadType.FRAGMENTATION, () -> ICBMEntities.MISSILE_SAM.get(), 1.0F,
                    EntityMissileActionable.FlightMode.HOMING, 140, 1.4D, new Item.Properties()));
    public static final DeferredItem<Item> CLUSTER_MISSILE = ITEMS.register("cluster_missile",
            () -> new MissileItem(WarheadType.CLUSTER, () -> ICBMEntities.MISSILE_GENERIC.get(), 1.0F,
                    EntityMissileActionable.FlightMode.DIRECT, 100, 1.2D, new Item.Properties()));
    public static final DeferredItem<Item> HELD_ITEM_MISSILE = ITEMS.register("held_item_missile",
            () -> new MissileItem(WarheadType.CONDENSED, () -> ICBMEntities.MISSILE_HELD_ITEM.get(), 1.0F,
                    EntityMissileActionable.FlightMode.DIRECT, 100, 1.2D, new Item.Properties()));
    public static final DeferredItem<Item> EMPTY_BOMBLET = ITEMS.register("empty_bomblet", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> EXPLOSIVE_BOMBLET = ITEMS.register("explosive_bomblet", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PARACHUTE = ITEMS.register("parachute", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BALLOON = ITEMS.register("balloon", () -> new Item(new Item.Properties()));

    // ---- tools & devices ----
    public static final DeferredItem<Item> ANTIDOTE = ITEMS.register("antidote", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> DEFUSER = ITEMS.register("defuser", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> RADAR_GUN = ITEMS.register("radar_gun", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> REMOTE_DETONATOR = ITEMS.register("remote_detonator",
            () -> new DetonatorItem(128.0D, true, new Item.Properties()));
    public static final DeferredItem<Item> LASER_DETONATOR = ITEMS.register("laser_detonator",
            () -> new DetonatorItem(48.0D, false, new Item.Properties()));
    public static final DeferredItem<Item> ROCKET_LAUNCHER = ITEMS.register("rocket_launcher", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BALLISTIC_LAUNCHER = ITEMS.register("ballistic_launcher", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BATTERY = ITEMS.register("battery", () -> new Item(new Item.Properties()));

    // ---- raw materials ----
    public static final DeferredItem<Item> POISON_POWDER = ITEMS.register("poison_powder", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> SULFUR_DUST = ITEMS.register("sulfur_dust", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> SALTPETER = ITEMS.register("saltpeter", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> SALTPETER_BALL = ITEMS.register("saltpeter_ball", () -> new Item(new Item.Properties()));

    // ---- crafting resources (were meta-subtyped ItemCrafting in 1.12) ----
    public static final DeferredItem<Item> INGOT_STEEL = ITEMS.register("ingot_steel", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> INGOT_COPPER = ITEMS.register("ingot_copper", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CLUMP_STEEL = ITEMS.register("clump_steel", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLATE_STEEL = ITEMS.register("plate_steel", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLATE_IRON = ITEMS.register("plate_iron", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CIRCUIT_BASIC = ITEMS.register("circuit_basic", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CIRCUIT_ADVANCED = ITEMS.register("circuit_advanced", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CIRCUIT_ELITE = ITEMS.register("circuit_elite", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> WIRE_COPPER = ITEMS.register("wire_copper", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> WIRE_GOLD = ITEMS.register("wire_gold", () -> new Item(new Item.Properties()));

    // ---- block items ----
    public static final DeferredItem<BlockItem> GLASS_PRESSURE_PLATE = ITEMS.registerSimpleBlockItem("glass_pressure_plate", ICBMBlocks.GLASS_PRESSURE_PLATE);
    public static final DeferredItem<BlockItem> GLASS_BUTTON = ITEMS.registerSimpleBlockItem("glass_button", ICBMBlocks.GLASS_BUTTON);
    public static final DeferredItem<BlockItem> SPIKES = ITEMS.registerSimpleBlockItem("spikes", ICBMBlocks.SPIKES);
    public static final DeferredItem<BlockItem> SPIKES_POISON = ITEMS.registerSimpleBlockItem("spikes_poison", ICBMBlocks.SPIKES_POISON);
    public static final DeferredItem<BlockItem> SPIKES_FIRE = ITEMS.registerSimpleBlockItem("spikes_fire", ICBMBlocks.SPIKES_FIRE);
    public static final DeferredItem<BlockItem> CONCRETE = ITEMS.registerSimpleBlockItem("concrete", ICBMBlocks.CONCRETE);
    public static final DeferredItem<BlockItem> CONCRETE_COMPACT = ITEMS.registerSimpleBlockItem("concrete_compact", ICBMBlocks.CONCRETE_COMPACT);
    public static final DeferredItem<BlockItem> CONCRETE_REINFORCED = ITEMS.registerSimpleBlockItem("concrete_reinforced", ICBMBlocks.CONCRETE_REINFORCED);
    public static final DeferredItem<BlockItem> REINFORCED_GLASS = ITEMS.registerSimpleBlockItem("reinforced_glass", ICBMBlocks.REINFORCED_GLASS);
    public static final DeferredItem<BlockItem> EXPLOSIVES = ITEMS.registerSimpleBlockItem("explosives", ICBMBlocks.EXPLOSIVES);
    public static final DeferredItem<BlockItem> EMP_TOWER = ITEMS.registerSimpleBlockItem("emp_tower", ICBMBlocks.EMP_TOWER);
    public static final DeferredItem<BlockItem> RADAR_STATION = ITEMS.registerSimpleBlockItem("radar_station", ICBMBlocks.RADAR_STATION);
    public static final DeferredItem<BlockItem> LAUNCHER_FRAME = ITEMS.registerSimpleBlockItem("launcher_frame", ICBMBlocks.LAUNCHER_FRAME);
    public static final DeferredItem<BlockItem> LAUNCHER_CONNECTOR = ITEMS.registerSimpleBlockItem("launcher_connector", ICBMBlocks.LAUNCHER_CONNECTOR);
    public static final DeferredItem<BlockItem> LAUNCHER_BASE = ITEMS.registerSimpleBlockItem("launcher_base", ICBMBlocks.LAUNCHER_BASE);
    public static final DeferredItem<BlockItem> LAUNCHER_SCREEN = ITEMS.registerSimpleBlockItem("launcher_screen", ICBMBlocks.LAUNCHER_SCREEN);
    public static final DeferredItem<BlockItem> CRUISE_LAUNCHER = ITEMS.registerSimpleBlockItem("cruise_launcher", ICBMBlocks.CRUISE_LAUNCHER);
    public static final DeferredItem<BlockItem> RADIOACTIVE_DIRT = ITEMS.registerSimpleBlockItem("radioactive_dirt", ICBMBlocks.RADIOACTIVE_DIRT);
    public static final DeferredItem<BlockItem> RADIOACTIVE_STONE = ITEMS.registerSimpleBlockItem("radioactive_stone", ICBMBlocks.RADIOACTIVE_STONE);

    private ICBMItems()
    {
    }
}
