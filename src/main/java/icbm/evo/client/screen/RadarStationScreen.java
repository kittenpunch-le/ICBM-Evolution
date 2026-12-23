package icbm.evo.client.screen;

import icbm.evo.machine.MachineMenu;
import icbm.evo.machine.RadarStationBlockEntity;
import icbm.evo.machine.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

class RadarStationScreen extends MachineScreen<RadarStationBlockEntity> {
    private static final int MARKER = 0xFF00FF00, HOSTILE = 0xFFFFFF00, INCOMING = 0xFFFF0000, TRIGGER = 0xFFFF00FF;
    private static final int DISPLAY_X = 5, DISPLAY_Y = 18, HALF = 27, TEXT_X = DISPLAY_X + 56;
    private static final String KEY = "gui.icbm_evo.radar.";

    RadarStationScreen(MachineMenu menu, Inventory inventory, RadarStationBlockEntity machine) {
        super(menu, inventory, "gui.icbm_evo.radar", machine, "radar", 30);
    }

    @Override
    protected void build() {
        addNumber(18, 77, 29, KEY + "range", machine::getTriggerRange, Setting.TRIGGER_RANGE);
        addNumber(49, 77, 29, KEY + "range", machine::getDetectionRange, Setting.RANGE);
        addHint(4, 76, 14, 14, () -> Component.translatable(KEY + (hasShiftDown() ? "range.shift" : "range")));
        addHint(160, 3, 12, 12, () -> Component.translatable(KEY + (machine.isRedstoneOn() ? "redstone.on" : "redstone.off")));
        addRenderableWidget(new IconButton(leftPos + 160, topPos + 3, 12, 12, Component.translatable("block.minecraft.redstone_wire"), () -> true) {
            @Override
            protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                graphics.blit(TEXTURE, getX(), getY(), machine.isRedstoneOn() ? 0 : 12, isHoveredOrFocused() ? 24 : 0, width, height);
            }

            @Override
            public void onPress() {
                send(Setting.TOGGLE_REDSTONE, "");
            }
        });
    }

    /** Blocks between two lines of the grid. */
    private int getSpacing() {
        return Math.max(1, (int) (machine.getDetectionRange() * 0.4F));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        int left = leftPos + DISPLAY_X, top = topPos + DISPLAY_Y, x = left + HALF, y = top + HALF;
        int size = HALF * 2 + 1;
        float scale = HALF / (float) machine.getDetectionRange();
        graphics.enableScissor(left, top, left + size, top + size);
        graphics.fill(left, top, left + size, top + size, 0xFF000000);
        for (int line = 0; line * getSpacing() <= machine.getDetectionRange(); line++) {
            int offset = Math.round(line * getSpacing() * scale);
            for (int side : new int[]{-offset, offset}) {
                graphics.fill(x + side, top, x + side + 1, top + size, MARKER);
                graphics.fill(left, y + side, left + size, y + side + 1, MARKER);
            }
        }
        int trigger = Mth.ceil(machine.getTriggerRange() * scale);
        graphics.renderOutline(x - trigger, y - trigger, trigger * 2 + 1, trigger * 2 + 1, TRIGGER);
        for (RadarStationBlockEntity.Dot dot : machine.getDots()) {
            int dotX = x + Mth.floor(dot.x() * scale), dotY = y + Mth.floor(dot.z() * scale);
            graphics.fill(dotX, dotY, dotX + 2, dotY + 2, dot.incoming() ? INCOMING : HOSTILE);
        }
        graphics.disableScissor();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        long incoming = machine.getDots().stream().filter(RadarStationBlockEntity.Dot::incoming).count();
        graphics.drawString(font, String.valueOf(machine.getDots().size() - incoming), TEXT_X, DISPLAY_Y + 2, HOSTILE);
        graphics.drawString(font, String.valueOf(incoming), TEXT_X, DISPLAY_Y + 14, INCOMING);
        graphics.drawString(font, getSpacing() + "m", TEXT_X, DISPLAY_Y + 46, MARKER);
    }
}
