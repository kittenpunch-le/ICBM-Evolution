package icbm.evo.reg;

import icbm.evo.ICBMConstants;
import icbm.evo.content.block.BlockEMPTower;
import icbm.evo.content.block.BlockLauncherBase;
import icbm.evo.content.block.BlockRadarStation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * All ICBM-Evo blocks, ported from icbm.classic.content.reg.BlockReg (1.12).
 * 1.12 meta-subtyped blocks (spikes, concrete, radioactive) are split into
 * individual blocks, matching the original texture names.
 *
 * Phase 1: plain blocks with placeholder properties. Block-entity behavior
 * (explosives, launcher, radar, EMP tower) arrives in later phases.
 */
public final class ICBMBlocks
{
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ICBMConstants.MODID);

    private static BlockBehaviour.Properties props(float hardness, float resistance, MapColor color)
    {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).mapColor(color);
    }

    // ---- defensive / utility ----
    public static final DeferredBlock<Block> GLASS_PRESSURE_PLATE = BLOCKS.register("glass_pressure_plate",
            () -> new Block(props(2.0F, 8.0F, MapColor.STONE)));
    public static final DeferredBlock<Block> GLASS_BUTTON = BLOCKS.register("glass_button",
            () -> new Block(props(0.5F, 8.0F, MapColor.STONE)));
    public static final DeferredBlock<Block> REINFORCED_GLASS = BLOCKS.register("reinforced_glass",
            () -> new Block(props(6.0F, 120.0F, MapColor.STONE)));
    public static final DeferredBlock<Block> CONCRETE = BLOCKS.register("concrete",
            () -> new Block(props(4.0F, 10.0F, MapColor.STONE)));
    public static final DeferredBlock<Block> CONCRETE_COMPACT = BLOCKS.register("concrete_compact",
            () -> new Block(props(6.0F, 15.0F, MapColor.STONE)));
    public static final DeferredBlock<Block> CONCRETE_REINFORCED = BLOCKS.register("concrete_reinforced",
            () -> new Block(props(10.0F, 30.0F, MapColor.STONE)));

    // ---- hazard blocks ----
    public static final DeferredBlock<Block> SPIKES = BLOCKS.register("spikes",
            () -> new Block(props(4.0F, 10.0F, MapColor.STONE)));
    public static final DeferredBlock<Block> SPIKES_POISON = BLOCKS.register("spikes_poison",
            () -> new Block(props(4.0F, 10.0F, MapColor.PLANT)));
    public static final DeferredBlock<Block> SPIKES_FIRE = BLOCKS.register("spikes_fire",
            () -> new Block(props(4.0F, 10.0F, MapColor.TERRACOTTA_RED)));
    public static final DeferredBlock<Block> EXPLOSIVES = BLOCKS.register("explosives",
            () -> new Block(props(1.0F, 2.0F, MapColor.STONE)));
    public static final DeferredBlock<Block> RADIOACTIVE_DIRT = BLOCKS.register("radioactive_dirt",
            () -> new Block(props(0.5F, 2.0F, MapColor.DIRT)));
    public static final DeferredBlock<Block> RADIOACTIVE_STONE = BLOCKS.register("radioactive_stone",
            () -> new Block(props(3.0F, 6.0F, MapColor.STONE)));

    // ---- machines / launcher multiblock ----
    public static final DeferredBlock<Block> EMP_TOWER = BLOCKS.register("emp_tower",
            () -> new BlockEMPTower(props(5.0F, 15.0F, MapColor.METAL)));
    public static final DeferredBlock<Block> RADAR_STATION = BLOCKS.register("radar_station",
            () -> new BlockRadarStation(props(5.0F, 15.0F, MapColor.METAL)));
    public static final DeferredBlock<Block> LAUNCHER_FRAME = BLOCKS.register("launcher_frame",
            () -> new Block(props(5.0F, 15.0F, MapColor.METAL)));
    public static final DeferredBlock<Block> LAUNCHER_CONNECTOR = BLOCKS.register("launcher_connector",
            () -> new Block(props(5.0F, 15.0F, MapColor.METAL)));
    public static final DeferredBlock<Block> LAUNCHER_BASE = BLOCKS.register("launcher_base",
            () -> new BlockLauncherBase(props(8.0F, 20.0F, MapColor.METAL)));
    public static final DeferredBlock<Block> LAUNCHER_SCREEN = BLOCKS.register("launcher_screen",
            () -> new Block(props(5.0F, 15.0F, MapColor.METAL)));
    public static final DeferredBlock<Block> CRUISE_LAUNCHER = BLOCKS.register("cruise_launcher",
            () -> new Block(props(8.0F, 20.0F, MapColor.METAL)));

    private ICBMBlocks()
    {
    }
}