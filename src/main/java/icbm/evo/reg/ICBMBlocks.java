package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import icbm.evo.block.ExplosiveBlock;
import icbm.evo.block.RadioactiveBlock;
import icbm.evo.block.SpikesBlock;
import icbm.evo.explosive.Explosive;
import icbm.evo.machine.block.CruiseLauncherBlock;
import icbm.evo.machine.block.EmpTowerBlock;
import icbm.evo.machine.block.HorizontalMachineBlock;
import icbm.evo.machine.block.LauncherBaseBlock;
import icbm.evo.machine.block.LauncherConnectorBlock;
import icbm.evo.machine.block.LauncherFrameBlock;
import icbm.evo.machine.block.RadarStationBlock;
import icbm.evo.machine.launcher.LauncherScreenBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

public final class ICBMBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ICBMEvo.MOD_ID);

    /** Clicks like glass and is set off by everything that lands on it. Arrows cannot push the button. */
    private static final BlockSetType GLASS = BlockSetType.register(new BlockSetType(ICBMEvo.MOD_ID + ":glass", true, true, false,
        BlockSetType.PressurePlateSensitivity.EVERYTHING, SoundType.GLASS, BlockSetType.STONE.doorClose(), BlockSetType.STONE.doorOpen(),
        BlockSetType.STONE.trapdoorClose(), BlockSetType.STONE.trapdoorOpen(), BlockSetType.STONE.pressurePlateClickOff(), BlockSetType.STONE.pressurePlateClickOn(),
        BlockSetType.STONE.buttonClickOff(), BlockSetType.STONE.buttonClickOn()));

    public static final Map<Explosive, DeferredBlock<ExplosiveBlock>> EXPLOSIVES = explosives();

    public static final DeferredBlock<Block> CONCRETE = concrete("concrete", 28);
    public static final DeferredBlock<Block> CONCRETE_COMPACT = concrete("concrete_compact", 280);
    public static final DeferredBlock<Block> CONCRETE_REINFORCED = concrete("concrete_reinforced", 2800);
    public static final DeferredBlock<TransparentBlock> REINFORCED_GLASS = BLOCKS.register("reinforced_glass", () ->
        new TransparentBlock(Properties.ofFullCopy(Blocks.GLASS).strength(10, 48)));
    public static final DeferredBlock<PressurePlateBlock> GLASS_PRESSURE_PLATE = BLOCKS.register("glass_pressure_plate", () ->
        new PressurePlateBlock(GLASS, Properties.of().noCollission().strength(0.3F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<ButtonBlock> GLASS_BUTTON = BLOCKS.register("glass_button", () ->
        new ButtonBlock(GLASS, 20, Properties.of().noCollission().strength(0.5F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<SpikesBlock> SPIKES = spikes("spikes", SpikesBlock.Kind.PLAIN);
    public static final DeferredBlock<SpikesBlock> SPIKES_POISON = spikes("spikes_poison", SpikesBlock.Kind.POISON);
    public static final DeferredBlock<SpikesBlock> SPIKES_FIRE = spikes("spikes_fire", SpikesBlock.Kind.FIRE);
    public static final DeferredBlock<RadioactiveBlock> RADIOACTIVE_DIRT = BLOCKS.register("radioactive_dirt", () ->
        new RadioactiveBlock(Blocks.DIRT, Properties.ofFullCopy(Blocks.DIRT)));
    public static final DeferredBlock<RadioactiveBlock> RADIOACTIVE_STONE = BLOCKS.register("radioactive_stone", () ->
        new RadioactiveBlock(Blocks.STONE, Properties.ofFullCopy(Blocks.STONE)));

    // ---- machines
    public static final DeferredBlock<LauncherBaseBlock> LAUNCHER_BASE = machine("launcher_base", LauncherBaseBlock::new);
    public static final DeferredBlock<LauncherFrameBlock> LAUNCHER_FRAME = machine("launcher_frame", LauncherFrameBlock::new);
    public static final DeferredBlock<LauncherConnectorBlock> LAUNCHER_CONNECTOR = machine("launcher_connector", LauncherConnectorBlock::new);
    public static final DeferredBlock<HorizontalMachineBlock> LAUNCHER_SCREEN = machine("launcher_screen", p -> new HorizontalMachineBlock(p, LauncherScreenBlockEntity::new));
    public static final DeferredBlock<CruiseLauncherBlock> CRUISE_LAUNCHER = machine("cruise_launcher", CruiseLauncherBlock::new);
    public static final DeferredBlock<RadarStationBlock> RADAR_STATION = machine("radar_station", RadarStationBlock::new);
    public static final DeferredBlock<EmpTowerBlock> EMP_TOWER = machine("emp_tower", p -> new EmpTowerBlock(false, p));
    public static final DeferredBlock<EmpTowerBlock> EMP_TOWER_EXTENDER = machine("emp_tower_extender", p -> new EmpTowerBlock(true, p));

    private static <T extends Block> DeferredBlock<T> machine(String name, Function<Properties, T> factory) {
        return BLOCKS.registerBlock(name, factory, Properties.of().mapColor(MapColor.METAL).strength(10).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
    }

    private static Map<Explosive, DeferredBlock<ExplosiveBlock>> explosives() {
        Map<Explosive, DeferredBlock<ExplosiveBlock>> blocks = new EnumMap<>(Explosive.class);
        for (Explosive explosive : Explosive.values()) {
            blocks.put(explosive, BLOCKS.register(explosive.getSerializedName() + "_explosives", () ->
                new ExplosiveBlock(explosive, Properties.of().mapColor(MapColor.FIRE).strength(2, 2).sound(SoundType.WOOL).ignitedByLava())));
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static DeferredBlock<Block> concrete(String name, float resistance) {
        return BLOCKS.registerSimpleBlock(name, Properties.of().mapColor(MapColor.STONE).strength(10, resistance).requiresCorrectToolForDrops());
    }

    private static DeferredBlock<SpikesBlock> spikes(String name, SpikesBlock.Kind kind) {
        return BLOCKS.register(name, () -> new SpikesBlock(kind, Properties.of().mapColor(MapColor.METAL).strength(1).sound(SoundType.METAL)
            .noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    }

    private ICBMBlocks() {
    }
}
