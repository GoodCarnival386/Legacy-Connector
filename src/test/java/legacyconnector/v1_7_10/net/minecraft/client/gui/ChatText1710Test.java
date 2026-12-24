package legacyconnector.v1_7_10.net.minecraft.client.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent;
import legacyconnector.v1_7_10.net.minecraft.event.ClickEvent;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentText;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation;
import legacyconnector.v1_7_10.net.minecraft.util.ChatStyle;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

/** 1.7.10's chat texts: styles that inherit, the text with its codes, there and back from the modern game's, and what the chat window keeps of them. */
class ChatText1710Test {
    private static IChatComponent red(String text) {
        return new ChatComponentText(text).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED));
    }

    private static final ClickEvent CLICK = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/help");

    @Test
    void theCodesStandAroundEachPiece() {
        assertEquals("\u00a7ca\u00a7r\u00a7cb\u00a7r", red("a").appendText("b").getFormattedText(), "the second inherits the colour");
        assertEquals("ab", red("a").appendText("b").getUnformattedText());
        assertEquals("plain\u00a7r", new ChatComponentText("plain").getFormattedText());
        IChatComponent late = new ChatComponentText("a").appendText("b");
        late.setChatStyle(new ChatStyle().setBold(true));
        assertEquals("\u00a7la\u00a7r\u00a7lb\u00a7r", late.getFormattedText(), "a style given afterwards reaches the siblings");
    }

    @Test
    void walkingOverATextGivesCopiesOfItsSiblings() {
        IChatComponent text = red("a").appendText("b");
        List<IChatComponent> pieces = new ArrayList<>();
        text.forEach(pieces::add);
        assertSame(text, pieces.get(0));
        assertNotSame(text.getSiblings().get(0), pieces.get(1));
        assertEquals(text.getSiblings().get(0), pieces.get(1));
        pieces.get(1).getChatStyle().setColor(EnumChatFormatting.BLUE);
        assertEquals(EnumChatFormatting.RED, text.getSiblings().get(0).getChatStyle().getColor());
    }

    @Test
    void aTranslationsArgumentKeepsItsStyleInTheLine() {
        IChatComponent line = new ChatComponentTranslation("mcc.no.such.key", red("x"));
        line.getChatStyle().setBold(true);
        assertEquals("\u00a7lmcc.no.such.key\u00a7r", line.getFormattedText());
        assertTrue(((IChatComponent) ((ChatComponentTranslation) line).getFormatArgs()[0]).getChatStyle().getBold());
        List<IChatComponent> pieces = new ArrayList<>();
        line.forEach(pieces::add);
        assertFalse(pieces.contains(line), "a translation walks over its words, not itself");
    }

    @Test
    void aModernTextArrivesWithItsStyleAndGoesBackUnchanged() {
        Style style = Style.EMPTY.withColor(ChatFormatting.GREEN).withBold(false)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.OPEN_URL, "https://example.org"));
        IChatComponent text = IChatComponent.mcc$fromModern(Component.literal("a").withStyle(style));
        assertEquals("a", assertInstanceOf(ChatComponentText.class, text).getChatComponentText_TextValue());
        assertEquals(EnumChatFormatting.GREEN, text.getChatStyle().getColor());
        assertEquals("https://example.org", text.getChatStyle().getChatClickEvent().getValue());
        for (Component modern : new Component[] {
                Component.literal("a").withStyle(style),
                Component.literal("a").withColor(0x123456).append(Component.translatable("k", Component.literal("arg").withStyle(style), 3)),
                Component.translatableWithFallback("k", "else").withStyle(s -> s.withInsertion("i")), Component.keybind("key.jump"), Component.empty()}) {
            assertEquals(modern, IChatComponent.mcc$fromModern(modern).mcc$toModern());
        }
        IChatComponent line = IChatComponent.mcc$fromModern(Component.translatable("k", "one"));
        assertEquals("k", assertInstanceOf(ChatComponentTranslation.class, line).getKey());
    }

    /** ChatType makes the arguments of a player's line a Component[], which an old text cannot be put into. */
    @Test
    void aModPutsItsTextAmongTheArgumentsOfAPlayersLine() {
        var said = Component.translatable("chat.type.text", (Object[]) new Component[] {Component.literal("Dev"), Component.literal("home")});
        var old = assertInstanceOf(ChatComponentTranslation.class, IChatComponent.mcc$fromModern(said));
        old.getFormatArgs()[1] = red("there").setChatStyle(new ChatStyle().setChatClickEvent(CLICK));
        assertEquals("<Dev> there", old.getUnformattedText());
        var copy = new ChatComponentTranslation("%s", (Object[]) new String[] {"a"}).createCopy();
        ((ChatComponentTranslation) copy).getFormatArgs()[0] = red("b");
        assertEquals("b", copy.getUnformattedText());
    }

    @Test
    void whatAModSetsWinsOverTheModernStyle() {
        IChatComponent text = IChatComponent.mcc$fromModern(Component.literal("a").withColor(0x123456));
        assertNull(text.getChatStyle().getColor());
        text.getChatStyle().setColor(EnumChatFormatting.RED);
        assertEquals(Component.literal("a").withStyle(ChatFormatting.RED), text.mcc$toModern());
        text.getChatStyle().setColor(null);
        assertNull(text.mcc$toModern().getStyle().getColor());
    }

    @Test
    void thePrintedLineKeepsItsClicks() {
        IChatComponent message = red("see ");
        IChatComponent link = new ChatComponentText("here");
        link.getChatStyle().setChatClickEvent(CLICK);
        Component line = GuiNewChat.mcc$line(message.appendSibling(link));
        assertEquals("see here", line.getString());
        List<Component> pieces = line.toFlatList(Style.EMPTY);
        assertNull(pieces.get(0).getStyle().getClickEvent());
        assertEquals("/help", pieces.get(1).getStyle().getClickEvent().getValue());
        assertEquals(ChatFormatting.RED.getColor(), pieces.get(1).getStyle().getColor().getValue());
    }

    @Test
    void thePieceUnderTheMouseHasItsWords() {
        IChatComponent message = red("see ");
        IChatComponent link = new ChatComponentText("here");
        link.getChatStyle().setChatClickEvent(CLICK).setColor(EnumChatFormatting.BLUE);
        var line = GuiNewChat.mcc$line(message.appendSibling(link)).getVisualOrderText();
        assertEquals("\u00a7csee ", piece(line, 0).getUnformattedTextForChat());
        IChatComponent hit = piece(line, 24);
        assertEquals("\u00a79here", hit.getUnformattedTextForChat());
        assertEquals(CLICK, hit.getChatStyle().getChatClickEvent());
        assertNull(piece(line, 48));
    }

    private static IChatComponent piece(net.minecraft.util.FormattedCharSequence line, int x) {
        return GuiNewChat.mcc$piece(org.kylebeep.legacyconnector.core.client.ChatPieces.at(line, x, c -> 6 * c.getString().length()));
    }

    @Test
    void in164NothingClosesAPiece() {
        var c = ChatMessageComponent.createFromText("a").setColor(EnumChatFormatting.RED);
        assertEquals("\u00a7ca", c.toStringWithFormatting(true));
        assertEquals("a", c.toStringWithFormatting(false));
        assertEquals("\u00a7r\u00a7la", ChatMessageComponent.createFromText("a").setBold(true).toStringWithFormatting(true));
        assertEquals("\u00a7ca\u00a7rb", ChatMessageComponent.mcc$codes(IChatComponent.mcc$fromModern(
                Component.empty().append(Component.literal("a").withStyle(ChatFormatting.RED)).append("b")), true));
        assertEquals("<x> hi", ChatMessageComponent.mcc$codes(new ChatComponentText("<x> hi"), true));
    }
}
