package icbm.evo.machine.launcher;

import icbm.evo.reg.ICBMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Frame or connector. Does nothing but join launchers and screens. */
public class LauncherPartBlockEntity extends BlockEntity implements LauncherNetwork.Part {
    private final LauncherNetwork.Link link = new LauncherNetwork.Link(this);

    public LauncherPartBlockEntity(BlockPos pos, BlockState state) {
        super(ICBMBlockEntities.LAUNCHER_PART.get(), pos, state);
    }

    @Override
    public LauncherNetwork.Link getLink() {
        return link;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        link.onAdded();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        link.invalidate();
    }
}
