package icbm.evo.machine.block;

import icbm.evo.machine.RadarStationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import javax.annotation.Nullable;
import java.util.Locale;

public class RadarStationBlock extends HorizontalMachineBlock {
    public enum Status implements StringRepresentable {
        OFF, ON, WARNING, DANGER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Status> STATUS = EnumProperty.create("status", Status.class);

    public RadarStationBlock(Properties properties) {
        super(properties, RadarStationBlockEntity::new);
        registerDefaultState(defaultBlockState().setValue(STATUS, Status.OFF));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STATUS);
    }

    /** Strong power reaches through the blocks around, so their neighbours have to know as well. */
    public void updateNeighbors(Level level, BlockPos pos) {
        level.updateNeighborsAt(pos, this);
        for (Direction side : Direction.values()) {
            level.updateNeighborsAt(pos.relative(side), this);
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction side) {
        return level.getBlockEntity(pos) instanceof RadarStationBlockEntity radar && radar.isRedstoneOn();
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof RadarStationBlockEntity radar ? radar.getSignal() : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return getSignal(state, level, pos, side);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, level, pos, next, moved);
        if (!state.is(next.getBlock()) && state.getValue(STATUS) == Status.DANGER) {
            updateNeighbors(level, pos);
        }
    }
}
