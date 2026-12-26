package legacyconnector.v1_7_10.net.minecraft.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The answer to the question about a link clicked in a mod's own chat screen: yes opens it once, both answers come back to the chat. */
class ChatLinkAnswer1710Test {
    private static final URI LINK = URI.create("https://example.com/page");

    public static class Game extends Minecraft {
        List<GuiScreen> shown;

        @Override
        public void displayGuiScreen(GuiScreen screen) {
            shown.add(screen);
        }
    }

    public static class OwnChat extends GuiChat {
        final List<URI> opened = new ArrayList<>();

        @Override
        public void mcc$open(URI link) {
            opened.add(link);
        }
    }

    private Game game;
    private OwnChat chat;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void asked() throws ReflectiveOperationException {
        game = Allocated.of(Game.class);
        game.shown = new ArrayList<>();
        chat = new OwnChat();
        chat.mc = game;
        Allocated.set(chat, GuiChat.class, "clickedURI", LINK);
    }

    @Test
    void yesOpensTheLinkOnce() {
        chat.confirmClicked(true, 0);
        assertEquals(List.of(LINK), chat.opened);
        assertEquals(1, game.shown.size());
        assertSame(chat, game.shown.get(0));
        chat.confirmClicked(true, 0);
        assertEquals(1, chat.opened.size(), "the question is answered");
    }

    @Test
    void noOnlyComesBack() {
        chat.confirmClicked(false, 0);
        assertEquals(List.of(), chat.opened);
        assertSame(chat, game.shown.get(0));
    }

    @Test
    void anotherQuestionIsNotItsOwn() {
        chat.confirmClicked(true, 7);
        assertEquals(List.of(), chat.opened);
        assertEquals(List.of(), game.shown);
    }
}
