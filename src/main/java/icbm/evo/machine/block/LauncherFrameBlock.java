package icbm.evo.machine.block;

import icbm.evo.machine.launcher.LauncherPartBlockEntity;
import icbm.evo.reg.ICBMBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Locale;

/** Tower next to a launch pad that carries power, missiles and orders. */
public class LauncherFrameBlock extends HorizontalMachineBlock {
    public enum Part implements StringRepresentable {
        TOP, MIDDLE, BOTTOM;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    public LauncherFrameBlock(Properties properties) {
        super(properties, LauncherPartBlockEntity::new);
        registerDefaultState(defaultBlockState().setValue(PART, Part.MIDDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PART);
    }

    private BlockState connect(BlockState state, LevelReader level, BlockPos pos) {
        boolean above = isTower(level.getBlockState(pos.above())), below = isTower(level.getBlockState(pos.below()));
        return state.setValue(PART, above == below ? Part.MIDDLE : below ? Part.TOP : Part.BOTTOM);
    }

    private boolean isTower(BlockState state) {
        return state.is(this) || state.is(ICBMBlocks.LAUNCHER_SCREEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connect(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side.getAxis().isVertical() ? connect(state, level, pos) : state;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
