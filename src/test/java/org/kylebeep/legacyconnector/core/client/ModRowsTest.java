package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.RunningGame;

class ModRowsTest {
    private int left = 39, right = 39;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private boolean raise(String element, int by) {
        return ModRows.post(element, () -> left, () -> right, () -> {
            left += by;
            right += by;
            return true;
        });
    }

    @Test
    void whatAHandlerAddsMovesTheGamesRows() throws Exception {
        try (var game = new RunningGame()) {
            Gui gui = Allocated.of(Gui.class);
            Allocated.set(game.minecraft, Minecraft.class, "gui", gui);
            gui.leftHeight = gui.rightHeight = 39;
            assertTrue(raise("ALL", 6));
            assertEquals(45, gui.leftHeight);
            assertEquals(45, gui.rightHeight);
            // the game drew its hearts: both count that row themselves
            gui.leftHeight += 10;
            left += 10;
            raise("HEALTH", 4);
            assertEquals(59, gui.leftHeight);
            // drawn before the rows today, after them in the old game
            raise("HOTBAR", 20);
            assertEquals(59, gui.leftHeight);
        }
    }
}
