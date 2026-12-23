package icbm.evo.client.screen;

import icbm.evo.machine.MachineMenu;
import icbm.evo.machine.Setting;
import icbm.evo.machine.launcher.LauncherBaseBlockEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

class LauncherBaseScreen extends MachineScreen<LauncherBaseBlockEntity> {
    private static final String KEY = "gui.icbm_evo.launcher_base.";

    LauncherBaseScreen(MachineMenu menu, Inventory inventory, LauncherBaseBlockEntity machine) {
        super(menu, inventory, "gui.icbm_evo.launcher_base", machine, "silo_base", 30);
        imageWidth = 176;
    }

    @Override
    protected void build() {
        addNumber(17, 17, 30, KEY + "lock_height", machine::getLockHeight, Setting.LOCK_HEIGHT);
        addNumber(82, 17, 30, KEY + "group_id", machine::getGroupId, Setting.GROUP_ID);
        addNumber(127, 17, 30, KEY + "group_index", machine::getGroupIndex, Setting.GROUP_INDEX);
        addNumber(17, 33, 30, KEY + "firing_delay", machine::getFiringDelay, Setting.FIRING_DELAY);
        addHint(4, 16, 14, 14, KEY + "lock_height");
        addHint(68, 16, 14, 14, KEY + "group_id");
        addHint(113, 16, 14, 14, KEY + "group_index");
        addHint(4, 32, 14, 14, KEY + "firing_delay");
        addHint(157, 3, 15, 15, "gui.icbm_evo.button.face.tooltip");
        addRenderableWidget(new IconButton(leftPos + 157, topPos + 3, 15, 15, Component.translatable("gui.icbm_evo.button.face.tooltip"), () -> true) {
            @Override
            protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                String letter = machine.getSeatSide().getSerializedName().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
                boolean ready = isHovered() && (hasAltDown() || hasShiftDown());
                graphics.drawCenteredString(font, letter, getX() + width / 2, getY() + 4, ready ? 0xFFFFA0 : 0xFFFFFF);
            }

            @Override
            protected boolean clicked(double mouseX, double mouseY) {
                return super.clicked(mouseX, mouseY) && (hasAltDown() || hasShiftDown());
            }

            @Override
            public void onPress() {
                send(Setting.ROTATE_SEAT, hasShiftDown() ? "left" : "right");
            }
        });
    }
}
