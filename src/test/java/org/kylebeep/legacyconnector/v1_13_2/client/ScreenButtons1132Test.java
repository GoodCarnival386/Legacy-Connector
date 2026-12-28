package org.kylebeep.legacyconnector.v1_13_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The button list of Forge 25's InitGuiEvent was a plain list: replacing, putting between and sorting all work on it. */
class ScreenButtons1132Test {
    private Screen screen;
    private List<Button> buttons;
    private Button a, b, c;

    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    private static Button button(int x) throws ReflectiveOperationException {
        Button made = Allocated.of(Button.class);
        made.setX(x);
        return made;
    }

    @BeforeEach
    void screen() throws ReflectiveOperationException {
        screen = Allocated.of(TitleScreen.class);
        Allocated.set(screen, Screen.class, "children", new ArrayList<GuiEventListener>());
        Allocated.set(screen, Screen.class, "renderables", new ArrayList<>());
        Allocated.set(screen, Screen.class, "narratables", new ArrayList<>());
        var event = new ScreenEvent.Init.Post(screen, screen.children, w -> {
            screen.children.add(w);
            screen.renderables.add((Button) w);
            screen.narratables.add((NarratableEntry) w);
        }, w -> {
            screen.children.remove(w);
            screen.renderables.remove(w);
            screen.narratables.remove(w);
        });
        buttons = ScreenButtons1132.buttons(event);
        a = button(3);
        b = button(2);
        c = button(1);
        screen.children.add(Allocated.of(EditBox.class));
        buttons.addAll(List.of(a, b, c));
    }

    private void holds(Button... wanted) {
        assertEquals(List.of(wanted), buttons);
        assertEquals(wanted.length + 1, screen.children.size());
        assertEquals(java.util.Set.of(wanted), java.util.Set.copyOf(screen.renderables));
        assertEquals(wanted.length, screen.renderables.size());
        assertEquals(wanted.length, screen.narratables.size());
    }

    @Test
    void aButtonIsReplacedInItsPlace() throws ReflectiveOperationException {
        Button other = button(9);
        assertSame(b, buttons.set(1, other));
        holds(a, other, c);
        assertEquals(List.of(a, other, c), screen.renderables);
    }

    @Test
    void aButtonIsPutBetween() throws ReflectiveOperationException {
        Button other = button(9);
        buttons.add(1, other);
        holds(a, other, b, c);
        buttons.remove(a);
        holds(other, b, c);
    }

    @Test
    void theListIsSorted() {
        buttons.sort(Comparator.comparingInt(Button::getX));
        holds(c, b, a);
    }
}
