package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiIngame;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiNewChat;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.OwnChat1122;

/** A mod's {@code GuiNewChat} in the HUD's private chat field is the chat the game uses. */
class OwnChat1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void theChatPutIntoTheHudIsItsChat() {
        GuiIngame hud = new GuiIngame(null);
        assertSame(GuiNewChat.mcc$INSTANCE, hud.getChatGUI());
        OwnChat1122 own = new OwnChat1122();
        ObfuscationReflectionHelper.setPrivateValue(GuiIngame.class, hud, own, "persistantChatGUI");
        assertSame(own, hud.getChatGUI());
        assertTrue(Chat1122.isOwn(own));
        assertFalse(Chat1122.isOwn(GuiNewChat.mcc$INSTANCE));
    }

    @Test
    void theGameLearnsWhetherItsOwnPartWasDone() {
        OwnChat1122 own = new OwnChat1122();
        var sent = Chat1122.ask(own, "testing", c -> {
            c.addToSentMessages("hello");
            return null;
        });
        assertFalse(sent.gameReached(), "the mod kept it to itself: the game's chat keeps a copy");
        assertEquals(List.of("hello"), own.sent);
        var scrolled = Chat1122.ask(own, "testing", c -> {
            c.scroll(3);
            return null;
        });
        assertTrue(scrolled.gameReached(), "super was called: not a second time");
        assertEquals(3, own.scrolled);
    }

    @Test
    void aFailingChatGivesNoAnswer() {
        assertNull(Chat1122.ask(new OwnChat1122(), "testing", GuiNewChat::getLineCount));
    }
}
