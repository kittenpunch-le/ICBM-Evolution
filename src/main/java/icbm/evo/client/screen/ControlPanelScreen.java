package icbm.evo.client.screen;

import icbm.evo.machine.MachineMenu;
import icbm.evo.machine.launcher.LauncherScreenBlockEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/** Screen of the launcher control panel. */
class ControlPanelScreen extends MachineScreen<LauncherScreenBlockEntity> {
    ControlPanelScreen(MachineMenu menu, Inventory inventory, LauncherScreenBlockEntity machine) {
        super(menu, inventory, "gui.icbm_evo.launcher_screen", machine, "silo_screen", 30);
    }

    @Override
    protected void build() {
        addTarget(machine);
        addLaunchButton(machine);
        addHint(60, 32, 60, 12, "gui.icbm_evo.launcher_screen.inaccuracy.info");
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        String inaccuracy = String.format(Locale.ROOT, "%.2f", machine.getInaccuracy());
        graphics.drawString(font, Component.translatable("gui.icbm_evo.launcher_screen.inaccuracy", inaccuracy), 60, 32, TEXT_COLOR, false);
    }
}
