package icbm.evo.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Text box tied to a value on the server. Sends what was typed once the cursor leaves it, or on enter. */
class ValueField extends EditBox {
    private static final int ERROR_COLOR = 0xFFFF0101;

    private final Supplier<String> source;
    private final Predicate<String> check;
    private final Consumer<String> send;
    @Nullable
    private final Component errorText;
    private String shown = "";
    private boolean wrong;

    ValueField(Font font, int x, int y, int width, int height, int maxLength, Component label, Supplier<String> source,
               Predicate<String> check, @Nullable Component errorText, Consumer<String> send) {
        // The frame goes around the given space, as in the background picture
        super(font, x - 1, y - 1, width + 2, height + 2, label);
        this.source = source;
        this.check = check;
        this.send = send;
        this.errorText = errorText;
        setMaxLength(maxLength);
        tick();
    }

    /** Follows the server while nobody types. */
    void tick() {
        if (!isFocused() && !wrong) {
            String current = source.get();
            if (!current.equals(getValue())) {
                shown = current;
                setValue(current);
                moveCursorToStart(false);
            }
        }
    }

    @Override
    public void setFocused(boolean focused) {
        boolean had = isFocused();
        super.setFocused(focused);
        if (focused && !had) {
            shown = getValue();
        } else if (!focused && had) {
            submit();
        }
    }

    void submit() {
        String typed = getValue();
        wrong = !check.test(typed);
        if (!wrong && !typed.equals(shown)) {
            shown = typed;
            send.accept(typed);
        }
    }

    @Nullable
    Component getError() {
        return wrong ? errorText : null;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (wrong) {
            graphics.hLine(getX(), getX() + width - 1, getY() + height - 1, ERROR_COLOR);
        }
    }
}
