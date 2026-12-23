package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ICBMTags {
    /** Blocks that blasts never throw as entities. */
    /** Blocks nothing in the mod destroys, not even antimatter. */
    public static final TagKey<Block> BLAST_PROOF = block("blast_proof");
    public static final TagKey<Block> NEVER_FLYING = block("never_flying_blocks");
    /** Blocks a missile smashes through without exploding. */
    public static final TagKey<Block> MISSILE_BREAKS = block("missiles_break");
    /** Blocks exothermic and endothermic blasts treat as rock, dirt, sand and plants. */
    public static final TagKey<Block> BEAM_ROCK = block("beam_rock");
    public static final TagKey<Block> BEAM_DIRT = block("beam_dirt");
    public static final TagKey<Block> BEAM_SAND = block("beam_sand");
    public static final TagKey<Block> BEAM_PLANTS = block("beam_plants");

    public static final TagKey<Item> MISSILES = item("missiles");
    public static final TagKey<Item> EXPLOSIVES = item("explosives");
    public static final TagKey<Item> GRENADES = item("grenades");
    /** Items a cluster missile, item holder missile, parachute or balloon refuses to carry. */
    public static final TagKey<Item> CLUSTER_BANNED = item("cluster_banned");
    public static final TagKey<Item> HELD_ITEM_BANNED = item("held_item_banned");
    public static final TagKey<Item> CARGO_BANNED = item("cargo_banned");

    /** Living things surface to air missiles and radars should react to, besides missiles. */
    public static final TagKey<EntityType<?>> RADAR_TARGETS = TagKey.create(Registries.ENTITY_TYPE, ICBMEvo.id("radar_targets"));

    private static TagKey<Block> block(String name) {
        return TagKey.create(Registries.BLOCK, ICBMEvo.id(name));
    }

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, ICBMEvo.id(name));
    }

    private ICBMTags() {
    }
}
