package icbm.evo.reg;

import icbm.evo.ICBMConstants;
import icbm.evo.content.block.TileEMPTower;
import icbm.evo.content.block.TileLauncherBase;
import icbm.evo.content.block.TileRadarStation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Block-entity types for ICBM-Evo machines (Phase 3).
 * Ported from the 1.12 tile entities: launcher base, radar station and EMP tower.
 */
public final class ICBMBlockEntities
{
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, ICBMConstants.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileLauncherBase>> LAUNCHER_BASE =
            BLOCK_ENTITIES.register("launcher_base",
                    () -> BlockEntityType.Builder.of(TileLauncherBase::new, ICBMBlocks.LAUNCHER_BASE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileRadarStation>> RADAR_STATION =
            BLOCK_ENTITIES.register("radar_station",
                    () -> BlockEntityType.Builder.of(TileRadarStation::new, ICBMBlocks.RADAR_STATION.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileEMPTower>> EMP_TOWER =
            BLOCK_ENTITIES.register("emp_tower",
                    () -> BlockEntityType.Builder.of(TileEMPTower::new, ICBMBlocks.EMP_TOWER.get()).build(null));

    private ICBMBlockEntities()
    {
    }
}