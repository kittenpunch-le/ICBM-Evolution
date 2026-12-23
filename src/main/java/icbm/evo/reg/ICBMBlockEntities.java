package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import icbm.evo.block.EnderExplosiveBlockEntity;
import icbm.evo.ICBMConfig;
import icbm.evo.explosive.Explosive;
import icbm.evo.item.BatteryItem;
import icbm.evo.machine.EmpExtenderBlockEntity;
import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.MachineBlockEntity;
import icbm.evo.machine.RadarStationBlockEntity;
import icbm.evo.machine.launcher.CruiseLauncherBlockEntity;
import icbm.evo.machine.launcher.LauncherBaseBlockEntity;
import icbm.evo.machine.launcher.LauncherNetwork;
import icbm.evo.machine.launcher.LauncherPartBlockEntity;
import icbm.evo.machine.launcher.LauncherScreenBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

public final class ICBMBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ICBMEvo.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnderExplosiveBlockEntity>> ENDER_EXPLOSIVES =
        register("ender_explosives", EnderExplosiveBlockEntity::new, ICBMBlocks.EXPLOSIVES.get(Explosive.ENDER));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LauncherBaseBlockEntity>> LAUNCHER_BASE =
        register("launcher_base", LauncherBaseBlockEntity::new, ICBMBlocks.LAUNCHER_BASE);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LauncherPartBlockEntity>> LAUNCHER_PART =
        register("launcher_part", LauncherPartBlockEntity::new, ICBMBlocks.LAUNCHER_FRAME, ICBMBlocks.LAUNCHER_CONNECTOR);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LauncherScreenBlockEntity>> LAUNCHER_SCREEN =
        register("launcher_screen", LauncherScreenBlockEntity::new, ICBMBlocks.LAUNCHER_SCREEN);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CruiseLauncherBlockEntity>> CRUISE_LAUNCHER =
        register("cruise_launcher", CruiseLauncherBlockEntity::new, ICBMBlocks.CRUISE_LAUNCHER);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RadarStationBlockEntity>> RADAR_STATION =
        register("radar_station", RadarStationBlockEntity::new, ICBMBlocks.RADAR_STATION);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EmpTowerBlockEntity>> EMP_TOWER =
        register("emp_tower", EmpTowerBlockEntity::new, ICBMBlocks.EMP_TOWER);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EmpExtenderBlockEntity>> EMP_TOWER_EXTENDER =
        register("emp_tower_extender", EmpExtenderBlockEntity::new, ICBMBlocks.EMP_TOWER_EXTENDER);

    /** Lets pipes, cables and other mods reach the machines and the battery. */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.EnergyStorage.ITEM, (stack, context) -> BatteryItem.createStorage(stack), ICBMItems.BATTERY);
        for (var type : List.of(LAUNCHER_BASE, CRUISE_LAUNCHER, RADAR_STATION, EMP_TOWER)) {
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type.get(), (machine, side) -> ICBMConfig.REQUIRES_POWER.get() ? ((MachineBlockEntity) machine).getEnergy() : null);
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type.get(), (machine, side) -> ((MachineBlockEntity) machine).getInventory());
        }
        // Extenders pass power and items on to the tower they stand on
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, EMP_TOWER_EXTENDER.get(), (part, side) -> ICBMConfig.REQUIRES_POWER.get() ? part : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, EMP_TOWER_EXTENDER.get(), (part, side) -> part);
        for (var type : List.of(LAUNCHER_PART, LAUNCHER_SCREEN)) {
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type.get(), (part, side) -> new LauncherNetwork.Energy(((LauncherNetwork.Part) part).getLink()));
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type.get(), (part, side) -> new LauncherNetwork.Items(((LauncherNetwork.Part) part).getLink()));
        }
    }

    @SafeVarargs
    private static <T extends BlockEntity> DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> register(String name, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<? extends Block>... blocks) {
        return BLOCK_ENTITIES.register(name, () -> BlockEntityType.Builder.of(factory, Arrays.stream(blocks).map(Supplier::get).toArray(Block[]::new)).build(null));
    }

    private ICBMBlockEntities() {
    }
}
