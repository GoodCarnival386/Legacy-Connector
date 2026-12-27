package org.kylebeep.legacyconnector.v1_13_2.client;

import java.util.AbstractList;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** {@code InitGuiEvent.getButtonList()} of Forge 25: the screen's own list of buttons, which a mod could also change. Since 1.14 the event lists every widget, read only. */
public final class ScreenButtons1132 {
    private ScreenButtons1132() {}

    public static List<Button> buttons(ScreenEvent.Init event) {
        return new AbstractList<>() {
            private List<Button> now() {
                return event.getListenersList().stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
            }

            @Override
            public Button get(int index) {
                return now().get(index);
            }

            @Override
            public int size() {
                return now().size();
            }

            /** The game keeps its widgets in the order they were added: a button put anywhere comes last. */
            @Override
            public void add(int index, Button button) {
                event.addListener(button);
                modCount++;
            }

            @Override
            public Button remove(int index) {
                Button button = get(index);
                event.removeListener((GuiEventListener) button);
                modCount++;
                return button;
            }
        };
    }
}
