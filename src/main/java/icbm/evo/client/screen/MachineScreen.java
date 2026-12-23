package icbm.evo.client.screen;

import icbm.evo.ICBMEvo;
import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.MachineBlockEntity;
import icbm.evo.machine.MachineMenu;
import icbm.evo.machine.RadarStationBlockEntity;
import icbm.evo.machine.Setting;
import icbm.evo.machine.launcher.CruiseLauncherBlockEntity;
import icbm.evo.machine.launcher.LauncherBaseBlockEntity;
import icbm.evo.machine.launcher.LauncherScreenBlockEntity;
import icbm.evo.machine.launcher.ScreenStatus;
import icbm.evo.network.MachineChangePayload;
import icbm.evo.radio.Radio;
import icbm.evo.radio.RadioDevice;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Shared parts of the machine screens: background, fields, power bar, radio and tooltips. Positions count from the corner of the window. */
public abstract class MachineScreen<T extends MachineBlockEntity> extends AbstractContainerScreen<MachineMenu> {
    protected static final int TEXT_COLOR = 0x404040;
    private static final ResourceLocation COMPONENTS = texture("components"), BUTTONS = texture("cruise_launcher");
    private static final int BAR_X = 141, BAR_Y = 66, BAR_WIDTH = 16, BAR_HEIGHT = 2;
    private static final int TOOLTIP_WIDTH = 200, HOVER_TICKS = 10;

    private record Hint(int x, int y, int width, int height, Supplier<Component> text) {
    }

    protected final T machine;
    private final ResourceLocation background;
    private final int titleX;
    private final List<ValueField> fields = new ArrayList<>();
    private final List<Hint> hints = new ArrayList<>();
    @Nullable
    private Hint hovered;
    private int hoverTicks;

    /** The one menu type of the mod leads here. */
    @SuppressWarnings("unchecked")
    public static MachineScreen<?> create(MachineMenu menu, Inventory inventory, Component blockName) {
        return switch (menu.getMachine()) {
            case LauncherBaseBlockEntity base -> new LauncherBaseScreen(menu, inventory, base);
            case LauncherScreenBlockEntity screen -> new ControlPanelScreen(menu, inventory, screen);
            case CruiseLauncherBlockEntity cruise -> new CruiseLauncherScreen(menu, inventory, cruise);
            case RadarStationBlockEntity radar -> new RadarStationScreen(menu, inventory, radar);
            case EmpTowerBlockEntity tower -> new EmpTowerScreen(menu, inventory, tower);
            default -> throw new IllegalArgumentException("No screen for " + menu.getMachine());
        };
    }

    protected MachineScreen(MachineMenu menu, Inventory inventory, String title, T machine, String texture, int titleX) {
        super(menu, inventory, Component.translatable(title));
        this.machine = machine;
        this.background = texture(texture);
        this.titleX = titleX;
        this.imageWidth = 175;
        this.imageHeight = machine.getLayout().inventoryY() + 82;
    }

    private static ResourceLocation texture(String name) {
        return ICBMEvo.id("textures/gui/gui_" + name + ".png");
    }

    // ---- building blocks

    /** Adds the parts of this machine. Called again whenever the window is resized. */
    protected abstract void build();

    @Override
    protected void init() {
        super.init();
        fields.clear();
        hints.clear();
        hovered = null;
        build();
        if (machine instanceof RadioDevice device) {
            Radio radio = device.getRadio();
            addField(135, 17, 34, Radio.MAX_LENGTH, Component.translatable("gui.icbm_evo.tooltip.radio.channel"), radio::getChannel, s -> true, null, Setting.CHANNEL);
            addHint(119, 16, 14, 14, () -> Component.translatable("gui.icbm_evo.tooltip.radio.channel"));
            addRenderableWidget(new IconButton(leftPos + 119, topPos + 16, 15, 15, Component.translatable("gui.icbm_evo.tooltip.radio.channel"), () -> true) {
                @Override
                protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                    if (isHovered() && hasAltDown()) {
                        graphics.blit(COMPONENTS, getX(), getY(), 15, 241, width, height);
                    } else if (radio.isDisabled()) {
                        graphics.blit(COMPONENTS, getX(), getY(), 0, 241, width, height);
                    }
                }

                @Override
                protected boolean clicked(double mouseX, double mouseY) {
                    return super.clicked(mouseX, mouseY) && hasAltDown();
                }

                @Override
                public void onPress() {
                    send(Setting.TOGGLE_RADIO, "");
                }
            });
        }
        addHint(BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT, this::describeEnergy);
    }

    protected void send(Setting setting, String value) {
        PacketDistributor.sendToServer(new MachineChangePayload(menu.containerId, setting, value));
    }

    private void addField(int x, int y, int width, int maxLength, Component label, Supplier<String> source, java.util.function.Predicate<String> check, @Nullable Component error, Setting setting) {
        ValueField field = new ValueField(font, leftPos + x, topPos + y, width, 12, maxLength, label, source, check, error, s -> send(setting, s));
        fields.add(field);
        addRenderableWidget(field);
        if (error != null) {
            addHint(x, y, width, 12, field::getError);
        }
    }

    protected void addNumber(int x, int y, int width, String label, Supplier<Integer> source, Setting setting) {
        addField(x, y, width, 10, Component.translatable(label), () -> String.valueOf(source.get()), s -> Setting.parseInt(s) != null,
            Component.translatable("gui.icbm_evo.error.format.number.int"), setting);
    }

    protected void addTarget(ScreenStatus.Targeted targeted) {
        addField(18, 17, 100, Setting.MAX_LENGTH, Component.translatable("gui.icbm_evo.tooltip.target"), () -> {
            Vec3 target = targeted.getTarget();
            return target == null ? "" : String.format(Locale.ROOT, "%.2f, %.2f, %.2f", target.x, target.y, target.z);
        }, s -> s.isBlank() || Setting.parsePosition(s) != null, Component.translatable("gui.icbm_evo.error.format.vector.3d"), Setting.TARGET);
        addHint(2, 16, 14, 14, "gui.icbm_evo.tooltip.target");
    }

    protected void addHint(int x, int y, int width, int height, String key) {
        addHint(x, y, width, height, () -> Component.translatable(key));
    }

    /** Text that shows up when the mouse rests there. May be null for now. */
    protected void addHint(int x, int y, int width, int height, Supplier<Component> text) {
        hints.add(new Hint(x, y, width, height, text));
    }

    /** The big red one. */
    protected void addLaunchButton(ScreenStatus.Holder holder) {
        addHint(24, 38, 28, 29, () -> holder.getScreenStatus().text());
        addRenderableWidget(new IconButton(leftPos + 24, topPos + 38, 28, 29, Component.translatable("gui.icbm_evo.launch"), () -> holder.getScreenStatus().ready()) {
            private boolean held;

            @Override
            protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                active = enabled.getAsBoolean();
                int v = !active ? 111 : held ? 76 : isHoveredOrFocused() ? 41 : 6;
                graphics.blit(BUTTONS, getX(), getY(), 182, v, width, height);
                if (!active) {
                    // Glass cover
                    com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                    graphics.blit(BUTTONS, getX() - 4, getY() - 4, 220, 5, 36, 36);
                }
            }

            @Override
            public void onPress() {
                held = true;
                send(Setting.LAUNCH, "");
            }

            @Override
            public boolean mouseReleased(double mouseX, double mouseY, int button) {
                held = false;
                return super.mouseReleased(mouseX, mouseY, button);
            }
        });
    }

    protected abstract static class IconButton extends AbstractButton {
        protected static final ResourceLocation TEXTURE = COMPONENTS;
        protected final BooleanSupplier enabled;

        protected IconButton(int x, int y, int width, int height, Component label, BooleanSupplier enabled) {
            super(x, y, width, height, label);
            this.enabled = enabled;
        }

        @Override
        protected abstract void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick);

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    // ---- power

    private Component describeEnergy() {
        int tick = machine.getTickCost(), action = machine.getActionCost();
        String key = "gui.icbm_evo.energy" + (tick > 0 ? action > 0 ? ".withCostAndAction" : ".withCost" : action > 0 ? ".withAction" : "");
        return Component.translatable(key, format(machine.getShownEnergy()), format(machine.getShownCapacity()), format(-tick), format(-action))
            .append("\n").append(Component.translatable("gui.icbm_evo.energy.input", format(machine.getShownInput())));
    }

    /** Short like 12.5k, or exact while shift is held. */
    private static String format(int energy) {
        if (hasShiftDown()) {
            return String.valueOf(energy);
        }
        double amount = Math.abs((double) energy);
        String unit = "";
        for (String next : List.of("k", "M", "G")) {
            if (amount < 1000) {
                break;
            }
            amount /= 1000;
            unit = next;
        }
        // Rounded down, so that it never looks like more than there is
        String number = String.format(Locale.ROOT, "%.1f", Math.floor(amount * 10) / 10).replace(".0", "");
        return (energy < 0 ? "-" : "") + number + unit;
    }

    // ---- drawing

    @Override
    protected void containerTick() {
        super.containerTick();
        fields.forEach(ValueField::tick);
        hoverTicks++;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderHint(graphics, mouseX, mouseY);
    }

    private void renderHint(GuiGraphics graphics, int mouseX, int mouseY) {
        Hint found = null;
        Component text = null;
        for (Hint hint : hints) {
            if (isHovering(hint.x, hint.y, hint.width, hint.height, mouseX, mouseY)) {
                Component candidate = hint.text.get();
                if (candidate != null && !candidate.getString().isEmpty()) {
                    found = hint;
                    text = candidate;
                    break;
                }
            }
        }
        if (found != hovered) {
            hovered = found;
            hoverTicks = 0;
        }
        if (text != null && hoverTicks >= HOVER_TICKS && menu.getCarried().isEmpty()) {
            graphics.renderTooltip(font, font.split(text, TOOLTIP_WIDTH), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int capacity = machine.getShownCapacity(), energy = machine.getShownEnergy();
        if (capacity > 0 && energy > 0) {
            int width = Math.clamp((long) BAR_WIDTH * energy / capacity, 1, BAR_WIDTH);
            graphics.blit(background, leftPos + BAR_X, topPos + BAR_Y, 256 - BAR_WIDTH, 0, width, BAR_HEIGHT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title.copy().withStyle(net.minecraft.ChatFormatting.GRAY), titleX, 6, TEXT_COLOR, false);
    }

    // ---- input

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (getFocused() instanceof ValueField field && field.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                setFocused(null);
                return true;
            }
            if (key != GLFW.GLFW_KEY_TAB) {
                // Typing an E must not close the screen
                field.keyPressed(key, scan, modifiers);
                return true;
            }
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (getFocused() instanceof ValueField field && !field.isMouseOver(mouseX, mouseY)) {
            setFocused(null);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void removed() {
        // Keeps what was typed right before closing
        if (getFocused() instanceof ValueField field) {
            field.submit();
        }
        super.removed();
    }
}
