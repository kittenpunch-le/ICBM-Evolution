package icbm.evo.content.block;

import com.mojang.serialization.MapCodec;
import icbm.evo.reg.ICBMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;

/** Radar station block — provides {@link TileRadarStation} and its server ticker. */
public class BlockRadarStation extends BaseEntityBlock
{
    public static final MapCodec<BlockRadarStation> CODEC = simpleCodec(BlockRadarStation::new);

    public BlockRadarStation(Properties properties)
    {
        super(properties);
    }

    @Override
    public MapCodec<BlockRadarStation> codec()
    {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new TileRadarStation(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType)
    {
        return level.isClientSide() ? null
                : createTickerHelper(blockEntityType, ICBMBlockEntities.RADAR_STATION.get(), TileRadarStation::tick);
    }
}