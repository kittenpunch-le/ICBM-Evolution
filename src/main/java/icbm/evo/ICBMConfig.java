package icbm.evo;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;

import java.util.List;

/** All settings. Defaults are the values ICBM-Classic shipped with. */
public final class ICBMConfig {
    private static final int MAX = Integer.MAX_VALUE;
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    // ---- general
    public static final BooleanValue REQUIRES_POWER, PROTECT_CLAIMS;
    public static final IntValue BLAST_MS_PER_TICK;
    public static final DoubleValue PROTECTION_CHEMICAL, PROTECTION_VIRAL, PROTECTION_RADIATION, PROTECTION_DEBILITATION;
    public static final BooleanValue PROTECTION_REQUIRES_HELMET;

    // ---- blasts
    public static final BooleanValue ALLOW_DAY_NIGHT, BLOCK_UPDATES;
    public static final DoubleValue CONDENSED_SIZE, CONDENSED_DAMAGE;
    public static final IntValue SHRAPNEL_COUNT, SHRAPNEL_DAMAGE, ANVIL_COUNT, ANVIL_DAMAGE, FRAGMENT_COUNT, FRAGMENT_DAMAGE;
    public static final DoubleValue FRAGMENT_SIZE, INCENDIARY_SIZE, REPULSIVE_SIZE, ATTRACTIVE_SIZE;
    public static final DoubleValue DEBILITATION_SIZE, COLORS_SIZE, SONIC_SIZE, EXOTHERMIC_SIZE, ENDOTHERMIC_SIZE, ANTIGRAVITY_SIZE, ENDER_SIZE;
    public static final DoubleValue CHEMICAL_SIZE, CHEMICAL_SCALE, CHEMICAL_MIN_DAMAGE, CONTAGIOUS_SIZE, CONTAGIOUS_SCALE, CONTAGIOUS_MIN_DAMAGE;
    public static final IntValue CHEMICAL_DURATION, CHEMICAL_BUILDUP, CONTAGIOUS_DURATION, CONTAGIOUS_BUILDUP;
    public static final IntValue BREACHING_DEPTH, BREACHING_WIDTH;
    public static final DoubleValue BREACHING_DAMAGE, BREACHING_ENERGY, BREACHING_ENERGY_SPREAD, BREACHING_ENERGY_AIR;
    public static final DoubleValue THERMOBARIC_SIZE, THERMOBARIC_ENERGY, THERMOBARIC_DAMAGE_RADIUS, THERMOBARIC_DAMAGE_MULTIPLIER;
    public static final DoubleValue NUCLEAR_SIZE, NUCLEAR_ENERGY, NUCLEAR_ROT, NUCLEAR_MEKANISM_RADIATION, NUCLEAR_MUTATION, NUCLEAR_DAMAGE_RADIUS, NUCLEAR_DAMAGE_MULTIPLIER;
    public static final DoubleValue ANTIMATTER_SIZE;
    public static final BooleanValue ANTIMATTER_BREAKS_BEDROCK, ANTIMATTER_DAMAGE_ON_REDMATTER_KILL;

    // ---- red matter
    public static final DoubleValue RED_DAMAGE, RED_MAX_SIZE, RED_START_SIZE, RED_MIN_SIZE, RED_KILL_SCALE, RED_GRAVITY_SCALE, RED_STARVE_SCALE, RED_FLYING_BLOCK_CHANCE;
    public static final IntValue RED_EDITS_PER_TICK, RED_RAYS_PER_TICK;
    public static final BooleanValue RED_AUDIO, RED_FLYING_BLOCKS;

    // ---- emp
    public static final DoubleValue EMP_SIZE, EMP_ENGINE_KILL, EMP_FUEL_BLOW, EMP_FUEL_BLOW_STRENGTH, EMP_MISSILE_KILL, EMP_MISSILE_TRIGGER;
    public static final BooleanValue EMP_MISSILES, EMP_CREEPERS, EMP_TILES, EMP_ENTITIES, EMP_GROUND_ITEMS, EMP_TILE_INVENTORY,
        EMP_ENTITY_INVENTORY, EMP_ITEM_INVENTORY, EMP_DRAIN_TILES, EMP_DRAIN_ENTITIES, EMP_DRAIN_ITEMS;

    // ---- flying blocks
    public static final BooleanValue FLYING_BLOCKS;
    public static final DoubleValue FLYING_BLOCK_DAMAGE;

    // ---- missiles
    public static final DoubleValue MISSILE_DIRECT_SPEED, MISSILE_SIM_SPEED, MISSILE_SIM_ENTER_SPEED, MISSILE_DAMAGE_SCALE, SAM_SPEED, SAM_DAMAGE, BOMBLET_DAMAGE, HELD_ITEM_BLOCK_DAMAGE;
    public static final IntValue MISSILE_SIM_EXIT, MISSILE_SIM_ENTER, MISSILE_ARC_LIMIT, MISSILE_CRUISE_FUEL, MISSILE_HANDHELD_FUEL, MISSILE_DAMAGE_LIMIT,
        SAM_RANGE, SAM_FUEL, CLUSTER_MAX_SIZE;
    public static final IntValue[] MISSILE_HEALTH = new IntValue[4];
    public static final DoubleValue SAM_HEALTH, CLUSTER_HEALTH, BOMBLET_HEALTH;
    public static final BooleanValue SAM_RADAR_ONLY;

    // ---- machines
    public static final IntValue LAUNCHER_RANGE, LAUNCHER_CAPACITY, LAUNCHER_COST;
    public static final DoubleValue LAUNCHER_INACCURACY, LAUNCHER_INACCURACY_DISTANCE, LAUNCHER_INACCURACY_LAUNCHERS;
    public static final IntValue RADAR_RANGE, RADAR_CAPACITY, RADAR_COST, RADAR_SCAN_TICKS, RADAR_SAM_TICKS;
    public static final IntValue EMP_TOWER_RANGE, EMP_TOWER_BONUS, EMP_TOWER_COST_AREA, EMP_TOWER_COST_TICK, EMP_TOWER_COST_TICK_CAP, EMP_TOWER_COOLDOWN, EMP_TOWER_INPUT;

    // ---- blocks and items
    public static final IntValue RADIOACTIVE_DELAY, RADIOACTIVE_RANGE, RADIOACTIVE_WITHER;
    public static final DoubleValue RADIOACTIVE_DECAY_CHANCE, RADIOACTIVE_EFFECT_CHANCE, RADIOACTIVE_DAMAGE, SPIKE_DAMAGE, SPIKE_POISON_DAMAGE, SPIKE_FIRE_DAMAGE;
    public static final BooleanValue RADIOACTIVE_RANDOM_ONLY;
    public static final IntValue BATTERY_CAPACITY, BATTERY_INPUT, BATTERY_OUTPUT;
    public static final ConfigValue<List<? extends String>> ARMOR_RATINGS;

    static {
        B.push("general");
        REQUIRES_POWER = flag("requires_power", true, "Machines need Forge Energy to work");
        PROTECT_CLAIMS = flag("protect_claims", true, "Blasts, red matter, EMPs and missiles leave land alone that another mod protects from explosions, such as claims of FTB Chunks and colonies of MineColonies");
        BLAST_MS_PER_TICK = B.comment("Server time, in milliseconds per tick, that large blasts may use. Lower keeps the server smoother, higher finishes blasts sooner.")
            .defineInRange("blast_ms_per_tick", 25, 1, 1000);
        B.push("protective_armor");
        PROTECTION_CHEMICAL = num("min_chemical_gas", 0.5, 0, 1);
        PROTECTION_VIRAL = num("min_viral_gas", 0.8, 0, 1);
        PROTECTION_RADIATION = num("min_radiation", 1, 0, 1);
        PROTECTION_DEBILITATION = num("min_debilitation_gas", 0.1, 0, 1);
        PROTECTION_REQUIRES_HELMET = flag("requires_helmet", true, "No protection is given without a helmet");
        ARMOR_RATINGS = B.comment("Armour that protects against gas and radiation, as item=rating. Example: \"othermod:hazmat_mask=0.75\"")
            .defineListAllowEmpty("item_ratings", List.of(), () -> "", o -> o instanceof String s && s.contains("="));
        B.pop(2);

        B.push("blast");
        ALLOW_DAY_NIGHT = flag("allow_day_night", true, "Exothermic and endothermic blasts change the time of day");
        BLOCK_UPDATES = flag("antimatter_block_updates", false, "Antimatter sends block updates. Slower, but water flows into the hole");
        CONDENSED_SIZE = num("condensed_size", 6, 1, MAX);
        CONDENSED_DAMAGE = num("condensed_damage", 10, 0, MAX);
        SHRAPNEL_COUNT = integer("shrapnel_fragments", 30, 1, 200);
        SHRAPNEL_DAMAGE = integer("shrapnel_damage", 11, 0, MAX);
        ANVIL_COUNT = integer("anvil_fragments", 25, 1, 200);
        ANVIL_DAMAGE = integer("anvil_damage", 30, 0, MAX);
        FRAGMENT_COUNT = integer("fragmentation_fragments", 15, 1, 200);
        FRAGMENT_DAMAGE = integer("fragmentation_damage", 11, 0, MAX);
        FRAGMENT_SIZE = num("fragmentation_explosion_size", 1.5, 0, 100);
        INCENDIARY_SIZE = num("incendiary_size", 14, 1, 200);
        REPULSIVE_SIZE = num("repulsive_size", 2, 1, 200);
        ATTRACTIVE_SIZE = num("attractive_size", 2, 1, 200);
        COLORS_SIZE = num("colors_size", 10, 1, 200);
        DEBILITATION_SIZE = num("debilitation_size", 20, 1, 200);
        CHEMICAL_SIZE = num("chemical_size", 20, 1, 200);
        CHEMICAL_DURATION = integer("chemical_duration", 600, 1, MAX);
        CHEMICAL_BUILDUP = integer("chemical_toxicity_buildup", 20, 0, MAX);
        CHEMICAL_SCALE = num("chemical_toxicity_scale", 0.1, 0, MAX);
        CHEMICAL_MIN_DAMAGE = num("chemical_min_damage", 1, 0, MAX);
        CONTAGIOUS_SIZE = num("contagious_size", 20, 1, 200);
        CONTAGIOUS_DURATION = integer("contagious_duration", 600, 1, MAX);
        CONTAGIOUS_BUILDUP = integer("contagious_toxicity_buildup", 10, 0, MAX);
        CONTAGIOUS_SCALE = num("contagious_toxicity_scale", 0.05, 0, MAX);
        CONTAGIOUS_MIN_DAMAGE = num("contagious_min_damage", 1, 0, MAX);
        SONIC_SIZE = num("sonic_size", 15, 1, 200);
        BREACHING_DEPTH = integer("breaching_depth", 7, 0, 200);
        BREACHING_WIDTH = integer("breaching_width", 1, 0, 20);
        BREACHING_DAMAGE = num("breaching_damage", 13, 0, MAX);
        BREACHING_ENERGY = num("breaching_energy", 15376, 0, MAX);
        BREACHING_ENERGY_SPREAD = num("breaching_energy_distance_scale", 0.25, 0, 1);
        BREACHING_ENERGY_AIR = num("breaching_energy_cost_distance", 0.35, 0, 1);
        THERMOBARIC_SIZE = num("thermobaric_size", 30, 1, 200);
        THERMOBARIC_ENERGY = num("thermobaric_energy", 80, 1, MAX);
        THERMOBARIC_DAMAGE_RADIUS = num("thermobaric_damage_radius", 50, 1, 500);
        THERMOBARIC_DAMAGE_MULTIPLIER = num("thermobaric_damage_multiplier", 1000, 0, MAX);
        NUCLEAR_SIZE = num("nuclear_size", 50, 1, 200);
        NUCLEAR_ENERGY = num("nuclear_energy", 80, 1, MAX);
        NUCLEAR_ROT = num("nuclear_radiation_size", 80, 0, 200);
        NUCLEAR_MEKANISM_RADIATION = B.comment("Only in All the Mods 10: strength, in Sv/h, of the Mekanism radiation that a nuclear blast leaves behind instead of radioactive blocks")
            .defineInRange("nuclear_mekanism_radiation", 1000.0, 0, 1_000_000);
        NUCLEAR_MUTATION = num("nuclear_mutation_size", 80, 0, 500);
        NUCLEAR_DAMAGE_RADIUS = num("nuclear_damage_radius", 50, 1, 500);
        NUCLEAR_DAMAGE_MULTIPLIER = num("nuclear_damage_multiplier", 1000, 0, MAX);
        EXOTHERMIC_SIZE = num("exothermic_size", 30, 1, 200);
        ENDOTHERMIC_SIZE = num("endothermic_size", 30, 1, 200);
        ANTIGRAVITY_SIZE = num("antigravitational_size", 30, 1, 200);
        ENDER_SIZE = num("ender_size", 20, 1, 200);
        ANTIMATTER_SIZE = num("antimatter_size", 55, 1, 200);
        ANTIMATTER_BREAKS_BEDROCK = flag("antimatter_breaks_bedrock", false, "Antimatter also removes bedrock and other unbreakable blocks");
        ANTIMATTER_DAMAGE_ON_REDMATTER_KILL = flag("antimatter_damage_on_redmatter_kill", false, "Antimatter still hurts entities when it cancels out a red matter blast");

        B.push("redmatter");
        RED_DAMAGE = num("damage", 2000, 0, MAX);
        RED_MAX_SIZE = num("max_size", 70, 1, 500);
        RED_START_SIZE = num("start_size", 1, 0.25, 500);
        RED_MIN_SIZE = num("min_size", 0.25, 0.01, 500);
        RED_KILL_SCALE = num("kill_radius_scale", 0.08, 0, 10);
        RED_GRAVITY_SCALE = num("gravity_scale", 2, 0, 10);
        RED_STARVE_SCALE = num("starve_multiplier", 0.99, 0, 1);
        RED_EDITS_PER_TICK = integer("max_edits_per_tick", 100, 1, MAX);
        RED_RAYS_PER_TICK = integer("raytraces_per_tick", 500, 1, MAX);
        RED_FLYING_BLOCK_CHANCE = num("flying_block_skip_chance", 0.8, 0, 1);
        RED_FLYING_BLOCKS = flag("spawn_flying_blocks", true, "Red matter tears blocks loose and pulls them in");
        RED_AUDIO = flag("audio", true, "Red matter makes noise");
        B.pop();

        B.push("emp");
        EMP_SIZE = num("size", 50, 1, 500);
        EMP_TILES = flag("affect_blocks", true, "Affects machines");
        EMP_ENTITIES = flag("affect_entities", true, "Affects entities");
        EMP_CREEPERS = flag("charge_creepers", true, "Charges creepers");
        EMP_GROUND_ITEMS = flag("affect_ground_items", true, "Affects items lying on the ground");
        EMP_TILE_INVENTORY = flag("affect_block_inventories", true, "Affects items stored in blocks");
        EMP_ENTITY_INVENTORY = flag("affect_entity_inventories", true, "Affects items carried by entities");
        EMP_ITEM_INVENTORY = flag("affect_item_inventories", true, "Affects items stored in other items");
        EMP_DRAIN_TILES = flag("drain_blocks", true, "Drains energy from blocks");
        EMP_DRAIN_ENTITIES = flag("drain_entities", true, "Drains energy from entities");
        EMP_DRAIN_ITEMS = flag("drain_items", true, "Drains energy from items");
        EMP_MISSILES = flag("affect_missiles", true, "Affects missiles in flight");
        EMP_ENGINE_KILL = num("missile_engine_kill_chance", 0.8, 0, 1);
        EMP_FUEL_BLOW = num("missile_fuel_blow_chance", 1, 0, 1);
        EMP_FUEL_BLOW_STRENGTH = num("missile_fuel_blow_strength", 1, 0.1, 100);
        EMP_MISSILE_KILL = num("missile_kill_chance", 0.5, 0, 1);
        EMP_MISSILE_TRIGGER = num("missile_trigger_chance", 0.1, 0, 1);
        B.pop();

        B.push("flying_blocks");
        FLYING_BLOCKS = flag("enabled", true, "Blasts can throw blocks as entities. Blocks in the tag icbm_evo:never_flying_blocks are always left out");
        FLYING_BLOCK_DAMAGE = num("damage_scale", 2, 0, 1000);
        B.pop(2);

        B.push("missile");
        MISSILE_DIRECT_SPEED = num("direct_speed", 2, 0.01, 20);
        MISSILE_SIM_SPEED = num("simulation_speed", 10, 0.01, 1000);
        MISSILE_SIM_EXIT = integer("simulation_exit_height", 500, 64, 100000);
        MISSILE_SIM_ENTER = integer("simulation_enter_height", 450, 64, 100000);
        MISSILE_ARC_LIMIT = integer("arc_distance_limit", 500, 0, 100000);
        MISSILE_SIM_ENTER_SPEED = num("simulation_enter_speed", 1, 0.01, 20);
        MISSILE_CRUISE_FUEL = integer("cruise_fuel", 200, 1, MAX);
        MISSILE_HANDHELD_FUEL = integer("handheld_fuel", 200, 1, MAX);
        int[] health = {50, 80, 100, 200};
        for (int i = 0; i < 4; i++) {
            MISSILE_HEALTH[i] = integer("tier_" + (i + 1) + "_health", health[i], 1, MAX);
        }
        MISSILE_DAMAGE_LIMIT = B.comment("Most damage a missile's impact can deal. -1 is no limit").defineInRange("impact_damage_limit", -1, -1, MAX);
        MISSILE_DAMAGE_SCALE = num("impact_damage_scale", 20, 0, MAX);
        SAM_SPEED = num("sam_speed", 4, 0.01, 20);
        SAM_DAMAGE = num("sam_damage", 100, 0, MAX);
        SAM_HEALTH = num("sam_health", 80, 1, MAX);
        SAM_RANGE = integer("sam_target_range", 30, 1, 500);
        SAM_FUEL = integer("sam_fuel", 200, 1, MAX);
        SAM_RADAR_ONLY = flag("sam_radar_map_only", false, "Surface to air missiles only see other missiles, not flying mobs");
        CLUSTER_HEALTH = num("cluster_health", 100, 1, MAX);
        CLUSTER_MAX_SIZE = integer("cluster_max_size", 200, 1, 10000);
        BOMBLET_HEALTH = num("bomblet_health", 5, 1, MAX);
        BOMBLET_DAMAGE = num("bomblet_impact_damage", 3, 0, MAX);
        HELD_ITEM_BLOCK_DAMAGE = num("held_item_block_damage_multiplier", 4, 0, MAX);
        B.pop();

        B.push("machines");
        LAUNCHER_RANGE = integer("launcher_range", 10000, 1, MAX);
        LAUNCHER_CAPACITY = integer("launcher_capacity", 1200, 0, MAX);
        LAUNCHER_COST = integer("launcher_cost", 1200, 0, MAX);
        LAUNCHER_INACCURACY = num("launcher_min_inaccuracy", 2, 0, MAX);
        LAUNCHER_INACCURACY_DISTANCE = num("launcher_distance_inaccuracy", 10, 0, MAX);
        LAUNCHER_INACCURACY_LAUNCHERS = num("launcher_count_inaccuracy", 1, 0, MAX);
        RADAR_RANGE = integer("radar_max_range", 500, 1, MAX);
        RADAR_CAPACITY = integer("radar_capacity", 20000, 0, MAX);
        RADAR_COST = integer("radar_cost", 1000, 0, MAX);
        RADAR_SCAN_TICKS = integer("radar_scan_ticks", 1, 1, MAX);
        RADAR_SAM_TICKS = integer("radar_sam_ticks", 40, 1, MAX);
        EMP_TOWER_RANGE = integer("emp_tower_max_base_range", 150, 1, MAX);
        EMP_TOWER_BONUS = integer("emp_tower_bonus_radius", 20, 0, MAX);
        EMP_TOWER_COST_AREA = integer("emp_tower_cost_area", 100, 0, MAX);
        EMP_TOWER_COST_TICK = integer("emp_tower_cost_tick", 10, 0, MAX);
        EMP_TOWER_COST_TICK_CAP = integer("emp_tower_cost_tick_cap", 100, 0, MAX);
        EMP_TOWER_COOLDOWN = integer("emp_tower_cooldown", 200, 0, MAX);
        EMP_TOWER_INPUT = integer("emp_tower_input", 10000, 0, MAX);
        B.pop();

        B.push("blocks_and_items");
        RADIOACTIVE_RANDOM_ONLY = flag("radioactive_random_tick_only", false, "Radioactive blocks only act on random ticks. Much weaker, but lighter on the server");
        RADIOACTIVE_DELAY = integer("radioactive_decay_delay", 5, 1, MAX);
        RADIOACTIVE_DECAY_CHANCE = num("radioactive_decay_chance", 0.0001, 0, 1);
        RADIOACTIVE_EFFECT_CHANCE = num("radioactive_effect_chance", 0.85, 0, 1);
        RADIOACTIVE_RANGE = integer("radioactive_effect_range", 5, 0, 64);
        RADIOACTIVE_DAMAGE = num("radioactive_effect_damage", 2, 0, MAX);
        RADIOACTIVE_WITHER = integer("radioactive_wither_duration", 20, 0, MAX);
        SPIKE_DAMAGE = num("spike_damage", 1, 0, MAX);
        SPIKE_POISON_DAMAGE = num("spike_poison_damage", 1, 0, MAX);
        SPIKE_FIRE_DAMAGE = num("spike_fire_damage", 1, 0, MAX);
        BATTERY_CAPACITY = integer("battery_capacity", 100000, 1, MAX);
        BATTERY_INPUT = integer("battery_input", 10000, 0, MAX);
        BATTERY_OUTPUT = integer("battery_output", 10000, 0, MAX);
        B.pop();
    }

    public static final ModConfigSpec SPEC = B.build();

    // ---- client only
    public static final BooleanValue ENGINE_SMOKE, LAUNCH_SMOKE, COLORED_BEAMS, JEI_PAYLOADS;
    public static final DoubleValue REDMATTER_RENDER_SCALE;
    public static final ModConfigSpec CLIENT_SPEC;

    static {
        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        ENGINE_SMOKE = c.comment("Missiles leave a smoke trail").define("missile_engine_smoke", true);
        LAUNCH_SMOKE = c.comment("Launch pads fill with smoke before launch").define("missile_launch_smoke", true);
        COLORED_BEAMS = c.comment("Red matter shines in random colours").define("redmatter_colored_beams", true);
        REDMATTER_RENDER_SCALE = c.comment("Size of the red matter sphere compared to its blast size").defineInRange("redmatter_render_scale", 0.05, 0.001, 1);
        JEI_PAYLOADS = c.comment("Show how to fill and empty missiles, parachutes and balloons in JEI, for every item").define("jei_payload_recipes", true);
        CLIENT_SPEC = c.build();
    }

    private static BooleanValue flag(String name, boolean def, String comment) {
        return B.comment(comment).define(name, def);
    }

    private static DoubleValue num(String name, double def, double min, double max) {
        return B.defineInRange(name, def, min, max);
    }

    private static IntValue integer(String name, int def, int min, int max) {
        return B.defineInRange(name, def, min, max);
    }

    private ICBMConfig() {
    }
}
