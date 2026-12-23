package icbm.evo.client.screen;

import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.MachineMenu;
import icbm.evo.machine.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;

class EmpTowerScreen extends MachineScreen<EmpTowerBlockEntity> {
    EmpTowerScreen(MachineMenu menu, Inventory inventory, EmpTowerBlockEntity machine) {
        super(menu, inventory, "gui.icbm_evo.emp_tower", machine, "emp_tower", 52);
    }

    @Override
    protected void build() {
        addNumber(18, 17, 40, "gui.icbm_evo.emp_tower.range", machine::getRange, Setting.RANGE);
        addHint(2, 16, 14, 14, "gui.icbm_evo.emp_tower.range");
        addLaunchButton(machine);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, "/ " + machine.getMaxRange(), 62, 19, TEXT_COLOR, false);
    }
}
