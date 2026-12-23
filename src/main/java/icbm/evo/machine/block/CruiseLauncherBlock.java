package icbm.evo.machine.block;

import icbm.evo.machine.launcher.CruiseLauncherBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class CruiseLauncherBlock extends HorizontalMachineBlock {
    public CruiseLauncherBlock(Properties properties) {
        super(properties, CruiseLauncherBlockEntity::new);
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction side) {
        return true;
    }
}
