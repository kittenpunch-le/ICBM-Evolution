package icbm.evo.explosive;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public enum Tier {
    ONE("one", ChatFormatting.GREEN), TWO("two", ChatFormatting.YELLOW), THREE("three", ChatFormatting.RED), FOUR("four", ChatFormatting.DARK_RED);

    private final String name;
    private final ChatFormatting color;

    Tier(String name, ChatFormatting color) {
        this.name = name;
        this.color = color;
    }

    public Component getDisplayName() {
        return Component.translatable("tier.icbm_evo." + name).withStyle(color);
    }
}
