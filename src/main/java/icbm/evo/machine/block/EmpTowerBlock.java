package icbm.evo.machine.block;

import icbm.evo.machine.EmpExtenderBlockEntity;
import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** Bottom of the tower, or one of the extenders on top of it. All of them open the same screen. */
public class EmpTowerBlock extends MachineBlock {
    private final boolean extender;

    public EmpTowerBlock(boolean extender, Properties properties) {
        super(properties, extender ? EmpExtenderBlockEntity::new : EmpTowerBlockEntity::new);
        this.extender = extender;
    }

    @Nullable
    @Override
    protected MachineBlockEntity getMachine(Level level, BlockPos pos) {
        return extender ? EmpTowerBlockEntity.findBelow(level, pos) : super.getMachine(level, pos);
    }
}
