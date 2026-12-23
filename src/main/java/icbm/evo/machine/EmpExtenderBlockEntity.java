package icbm.evo.machine;

import icbm.evo.reg.ICBMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only there so that the coil can be drawn turning. */
public class EmpExtenderBlockEntity extends BlockEntity {
    public EmpExtenderBlockEntity(BlockPos pos, BlockState state) {
        super(ICBMBlockEntities.EMP_TOWER_EXTENDER.get(), pos, state);
    }
}
