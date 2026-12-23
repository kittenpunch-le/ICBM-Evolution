package icbm.evo.client.screen;

import icbm.evo.machine.MachineMenu;
import icbm.evo.machine.launcher.CruiseLauncherBlockEntity;
import net.minecraft.world.entity.player.Inventory;

class CruiseLauncherScreen extends MachineScreen<CruiseLauncherBlockEntity> {
    CruiseLauncherScreen(MachineMenu menu, Inventory inventory, CruiseLauncherBlockEntity machine) {
        super(menu, inventory, "gui.icbm_evo.cruise_launcher", machine, "cruise_launcher", 52);
    }

    @Override
    protected void build() {
        addTarget(machine);
        addLaunchButton(machine);
    }
}
