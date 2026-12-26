package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.ingame.HandledScreen;
import legacyconnector.vb1_7_3.net.minecraft.screen.ScreenHandler;
import legacyconnector.vb1_7_3.org.lwjgl.input.Keyboard;
import legacyconnector.vb1_7_3.org.lwjgl.input.Mouse;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat;

/** What a Beta mod that draws beside the open window (a list of items) needs of it: its size by reflection, the slot under the mouse, the events it polls. */
class HookScreensB173Test {
    @BeforeAll static void boot() throws Exception { org.kylebeep.legacyconnector.GameForTests.boot(); }

    private static HandledScreen screen() {
        var container = new ScreenHandler() {
            @Override public boolean canUse(legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity player) { return true; }
        };
        container.slots.add(new legacyconnector.vb1_7_3.net.minecraft.screen.slot.Slot(null, 7, 8, 18));
        var screen = new HandledScreen(container) {
            @Override protected void drawBackground(float delta) {}
        };
        screen.width = 400;
        screen.height = 300;
        screen.mcc$panel(200, 100);
        return screen;
    }

    @Test void theSizeOfTheWindowIsFoundAmongTheDeclaredFieldsByItsBetaName() throws Exception {
        java.lang.reflect.Field size = null;
        for (var field : ReflectionCompat.getDeclaredFields(HandledScreen.class)) if (ReflectionCompat.getName(field) == "a") size = field; // by identity, as mods do
        assertNotNull(size);
        assertEquals(200, ReflectionCompat.getInt(size, screen()));
        assertEquals("size", ReflectionCompat.getName(Plain.class.getDeclaredField("size")));
    }

    static class Plain { int size; }

    @Test void theSlotUnderTheMouseIsFoundByItsBetaName() throws Exception {
        var method = ReflectionCompat.getDeclaredMethod(HandledScreen.class, "a", int.class, int.class);
        method.setAccessible(true);
        assertEquals(7, ((legacyconnector.vb1_7_3.net.minecraft.screen.slot.Slot) method.invoke(screen(), 110, 120)).index);
        assertNull(method.invoke(screen(), 130, 120));
    }

    @Test void aHookGetsTheHeldEventsAndTheWindowKeepsTheRest() {
        List<Object> events = List.of(new HookInputB173.MouseEvent(5, 6, 0, true, 0, true), new HookInputB173.MouseEvent(9, 9, 1, true, 0, false),
                new HookInputB173.KeyEvent(30, true, 'a', false), new HookInputB173.KeyEvent(48, true, 'b', true));
        var seen = new ArrayList<String>();
        var polled = HookInputB173.run(events, () -> {
            seen.add("last " + Keyboard.getEventCharacter());
            while (Mouse.next()) seen.add(Mouse.getEventX() + "," + Mouse.getEventY() + " " + Mouse.getEventButton() + " " + Mouse.getEventButtonState());
            while (Keyboard.next()) seen.add("key " + Keyboard.getEventCharacter());
        });
        assertEquals(List.of("last a", "5,6 0 true", "key b"), seen);
        assertEquals(new HookInputB173.Polled(true, true), polled);
        assertEquals(new HookInputB173.Polled(false, false), HookInputB173.run(events, () -> {}));
        assertFalse(Keyboard.next(), "what a hook leaves is dropped");
        assertFalse(Mouse.next());
    }
}
