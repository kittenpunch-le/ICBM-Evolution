package icbm.evo.machine.block;

import icbm.evo.machine.launcher.LauncherPartBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Joins launchers that do not touch. Shows which sides are connected to something. */
public class LauncherConnectorBlock extends MachineBlock {
    public LauncherConnectorBlock(Properties properties) {
        super(properties, LauncherPartBlockEntity::new);
        BlockState state = defaultBlockState();
        for (Direction side : Direction.values()) {
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(builder::add);
    }

    private static BlockState connect(BlockState state, Level level, BlockPos pos, Direction side) {
        BlockPos other = pos.relative(side);
        boolean connected = level.getCapability(Capabilities.EnergyStorage.BLOCK, other, side.getOpposite()) != null
            || level.getCapability(Capabilities.ItemHandler.BLOCK, other, side.getOpposite()) != null;
        return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), connected);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.values()) {
            state = connect(state, context.getLevel(), context.getClickedPos(), side);
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return level instanceof Level loaded ? connect(state, loaded, pos, side) : state;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
