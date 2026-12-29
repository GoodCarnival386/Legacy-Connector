package legacyconnector.v1_12_2.net.minecraft.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's "Open to LAN" screen: its parent and its two setting buttons. */
class ShareToLan1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Object read(GuiShareToLan screen, String name) throws ReflectiveOperationException {
        var field = GuiShareToLan.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(screen);
    }

    private static GuiShareToLan open(GuiScreen parent) {
        GuiShareToLan screen = new GuiShareToLan(parent);
        screen.width = 400;
        screen.height = 240;
        screen.initGui();
        return screen;
    }

    @Test
    void theScreenKeepsItsParent() throws Exception {
        GuiScreen parent = new GuiScreen() {
        };
        GuiShareToLan screen = new GuiShareToLan(parent);
        assertSame(parent, screen.mcc$parent());
        assertSame(parent, read(screen, "lastScreen"));
        assertEquals("survival", read(screen, "gameMode"));
    }

    /** 1.12: button 104, left of the middle, "Game Mode: Survival". */
    @Test
    void theGameModeButtonStartsAtSurvival() throws Exception {
        GuiButton button = (GuiButton) read(open(null), "gameModeButton");
        assertEquals(104, button.id);
        assertEquals(45, button.x);
        assertEquals(100, button.y);
        assertEquals(150, button.width);
        assertEquals(20, button.height);
        assertEquals(I18n.format("selectWorld.gameMode") + ": " + I18n.format("selectWorld.gameMode.survival"), button.displayString);
    }

    /** 1.12: button 103, right of the middle, "Allow Cheats: OFF". */
    @Test
    void theCheatsButtonStartsOff() throws Exception {
        GuiButton button = (GuiButton) read(open(null), "allowCheatsButton");
        assertEquals(103, button.id);
        assertEquals(205, button.x);
        assertEquals(100, button.y);
        assertEquals(150, button.width);
        String label = I18n.format("selectWorld.allowCommands");
        if (!label.endsWith(":")) label = label + ":";
        assertEquals(label + " " + I18n.format("options.off"), button.displayString);
    }
}
