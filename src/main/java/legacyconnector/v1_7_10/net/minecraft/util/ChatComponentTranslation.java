package legacyconnector.v1_7_10.net.minecraft.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class ChatComponentTranslation extends ChatComponentStyle {
    private final String key;
    private final Object[] formatArgs;

    public ChatComponentTranslation(String key, Object... args) {
        this.key = key;
        this.formatArgs = args;
        linkArguments();
    }

    /** An argument that is a text of its own takes from this one's style what its own does not say. */
    private void linkArguments() {
        for (Object arg : formatArgs) if (arg instanceof IChatComponent c) c.getChatStyle().setParentStyle(getChatStyle());
    }

    @Override
    public IChatComponent setChatStyle(ChatStyle style) {
        super.setChatStyle(style);
        linkArguments();
        return this;
    }

    /**
     * The pieces of the translated line (the words between the arguments, the arguments), then the siblings, never this component itself. The modern
     * game takes the line apart, as it is the one that has the languages; each piece carries its complete style.
     */
    @Override
    public java.util.Iterator<IChatComponent> iterator() {
        java.util.List<IChatComponent> pieces = new java.util.ArrayList<>();
        for (Component piece : mcc$self().withStyle(getChatStyle().mcc$modern()).toFlatList(net.minecraft.network.chat.Style.EMPTY)) {
            pieces.add(new ChatComponentText(piece.getString()).setChatStyle(ChatStyle.mcc$of(piece.getStyle())));
        }
        return com.google.common.collect.Iterators.concat(pieces.iterator(), createDeepCopyIterator(siblings));
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ChatComponentTranslation that && java.util.Arrays.equals(formatArgs, that.formatArgs) && key.equals(that.key)
                && super.equals(other);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * super.hashCode() + key.hashCode()) + java.util.Arrays.hashCode(formatArgs);
    }

    @Override
    public String toString() {
        return "TranslatableComponent{key='" + key + "', args=" + java.util.Arrays.toString(formatArgs) + ", siblings=" + siblings + ", style=" + getChatStyle() + '}';
    }

    public String getKey() {
        return key;
    }

    public Object[] getFormatArgs() {
        return formatArgs;
    }

    @Override
    public String getUnformattedTextForChat() {
        return mcc$self().getString();
    }

    @Override
    public IChatComponent createCopy() {
        Object[] args = java.util.Arrays.copyOf(formatArgs, formatArgs.length, Object[].class);
        for (int i = 0; i < args.length; i++) if (args[i] instanceof IChatComponent c) args[i] = c.createCopy();
        ChatComponentTranslation copy = new ChatComponentTranslation(key, args);
        copy.setChatStyle(getChatStyle().createShallowCopy());
        for (IChatComponent s : getSiblings()) copy.appendSibling(s.createCopy());
        return copy;
    }

    @Override
    protected MutableComponent mcc$self() {
        Object[] args = new Object[formatArgs.length];
        for (int i = 0; i < args.length; i++) {
            args[i] = formatArgs[i] instanceof IChatComponent c ? mcc$inside(c) : formatArgs[i];
        }
        return Component.translatable(key, args);
    }
}
