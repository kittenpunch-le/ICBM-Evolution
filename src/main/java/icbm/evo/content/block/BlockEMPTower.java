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

/** EMP tower block — provides {@link TileEMPTower} and its server ticker. */
public class BlockEMPTower extends BaseEntityBlock
{
    public static final MapCodec<BlockEMPTower> CODEC = simpleCodec(BlockEMPTower::new);

    public BlockEMPTower(Properties properties)
    {
        super(properties);
    }

    @Override
    public MapCodec<BlockEMPTower> codec()
    {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new TileEMPTower(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType)
    {
        return level.isClientSide() ? null
                : createTickerHelper(blockEntityType, ICBMBlockEntities.EMP_TOWER.get(), TileEMPTower::tick);
    }
}