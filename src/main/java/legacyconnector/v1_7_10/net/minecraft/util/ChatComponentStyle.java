package legacyconnector.v1_7_10.net.minecraft.util;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.network.chat.MutableComponent;

public abstract class ChatComponentStyle implements IChatComponent {
    protected List<IChatComponent> siblings = new ArrayList<>();
    private ChatStyle style;

    @Override
    public IChatComponent appendSibling(IChatComponent component) {
        component.getChatStyle().setParentStyle(getChatStyle());
        siblings.add(component);
        return this;
    }

    @Override
    public List<IChatComponent> getSiblings() {
        return siblings;
    }

    @Override
    public IChatComponent appendText(String text) {
        return appendSibling(new ChatComponentText(text));
    }

    @Override
    public IChatComponent setChatStyle(ChatStyle style) {
        this.style = style;
        for (IChatComponent sibling : siblings) sibling.getChatStyle().setParentStyle(getChatStyle());
        return this;
    }

    @Override
    public ChatStyle getChatStyle() {
        if (style == null) {
            style = new ChatStyle();
            for (IChatComponent sibling : siblings) sibling.getChatStyle().setParentStyle(style);
        }
        return style;
    }

    /**
     * 1.7.10's iterator over copies: every component of the given ones and of their siblings (depth first), each a copy
     * carrying a deep copy of its style, so the caller may change them without touching the originals.
     */
    public static Iterator createDeepCopyIterator(Iterable components) {
        List<IChatComponent> out = new ArrayList<>();
        for (Object o : components) {
            for (IChatComponent c : (IChatComponent) o) {
                IChatComponent copy = c.createCopy();
                copy.setChatStyle(copy.getChatStyle().createDeepCopy());
                out.add(copy);
            }
        }
        return out.iterator();
    }

    @Override
    public Iterator<IChatComponent> iterator() {
        return com.google.common.collect.Iterators.concat(java.util.Collections.<IChatComponent>singletonList(this).iterator(), createDeepCopyIterator(siblings));
    }

    @Override
    public final String getUnformattedText() {
        StringBuilder sb = new StringBuilder();
        for (IChatComponent c : this) sb.append(c.getUnformattedTextForChat());
        return sb.toString();
    }

    @Override
    public final String getFormattedText() {
        StringBuilder sb = new StringBuilder();
        for (IChatComponent c : this) {
            sb.append(c.getChatStyle().getFormattingCode()).append(c.getUnformattedTextForChat()).append(EnumChatFormatting.RESET);
        }
        return sb.toString();
    }

    /**
     * The modern component for this component alone; siblings and style are applied in {@link #mcc$toModern()}. The layer's own subclasses
     * answer their own; a mod's own component class (one extending ChatComponentStyle directly, as GTNHLib's number and fluid components do)
     * shows its {@link #getUnformattedTextForChat()}, the text 1.7.10 renders for it.
     */
    protected MutableComponent mcc$self() {
        String text = getUnformattedTextForChat();
        return net.minecraft.network.chat.Component.literal(text == null ? "" : text);
    }

    @Override
    public MutableComponent mcc$toModern() {
        MutableComponent out = mcc$self();
        if (style != null) out = out.withStyle(style.mcc$modern());
        for (IChatComponent s : siblings) out.append(mcc$inside(s));
        return out;
    }

    /** The modern form of a sibling or an argument of this one, without the style it takes from this one. */
    protected final MutableComponent mcc$inside(IChatComponent part) {
        if (!(part instanceof ChatComponentStyle c) || c.style == null) return part.mcc$toModern();
        MutableComponent out = c.mcc$self().withStyle(c.style.mcc$ownModern(style));
        for (IChatComponent s : c.siblings) out.append(c.mcc$inside(s));
        return out;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ChatComponentStyle that && siblings.equals(that.siblings) && getChatStyle().equals(that.getChatStyle());
    }

    /** 1.7.10 read the style's field here and failed for a component whose style nobody had asked for yet; that is left out. */
    @Override
    public int hashCode() {
        return 31 * getChatStyle().hashCode() + siblings.hashCode();
    }

    @Override
    public String toString() {
        return "BaseComponent{style=" + style + ", siblings=" + siblings + '}';
    }
}
