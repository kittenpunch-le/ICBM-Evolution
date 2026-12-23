package icbm.evo.radio;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

/** Channel settings of a machine. */
public class Radio {
    public static final int MAX_LENGTH = 32;
    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    private String channel;
    private boolean disabled;

    public Radio() {
        RandomSource random = RandomSource.create();
        StringBuilder name = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            name.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        }
        channel = name.toString();
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel.length() > MAX_LENGTH ? channel.substring(0, MAX_LENGTH) : channel;
    }

    public boolean isDisabled() {
        return disabled;
    }

    public void setDisabled(boolean disabled) {
        this.disabled = disabled;
    }

    public boolean hears(RadioMessage message) {
        return !disabled && !channel.isBlank() && channel.equals(message.channel());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("channel", channel);
        tag.putBoolean("disabled", disabled);
        return tag;
    }

    public void load(CompoundTag tag) {
        if (tag.contains("channel")) {
            setChannel(tag.getString("channel"));
        }
        disabled = tag.getBoolean("disabled");
    }
}
