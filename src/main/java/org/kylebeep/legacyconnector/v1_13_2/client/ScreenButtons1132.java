package org.kylebeep.legacyconnector.v1_13_2.client;

import java.util.AbstractList;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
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

            @Override
            public void add(int index, Button button) {
                Button next = index == size() ? null : get(index);
                event.addListener(button);
                if (next != null) {
                    var all = event.getScreen().children;
                    all.remove(all.size() - 1);
                    all.add(indexOf(all, next), button);
                }
                modCount++;
            }

            /** In the old one's place, so that a loop over the list that replaces its buttons meets each once. */
            @Override
            public Button set(int index, Button button) {
                Button old = get(index);
                if (old == button) return old;
                Screen screen = event.getScreen();
                screen.children.set(position(screen.children, index), button);
                boolean gone = indexOf(screen.children, old) < 0;   // a sort holds a button twice for a while
                replace(screen.renderables, old, gone, button);
                replace(screen.narratables, old, gone, button);
                return old;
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

    /** Where the button of this number stands among all widgets. */
    private static int position(List<GuiEventListener> all, int button) {
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) instanceof Button && button-- == 0) return i;
        }
        throw new IndexOutOfBoundsException();
    }

    private static int indexOf(List<?> list, Object one) {
        for (int i = 0; i < list.size(); i++) if (list.get(i) == one) return i;
        return -1;
    }

    private static <T> void replace(List<T> list, T old, boolean gone, T button) {
        int at = gone ? indexOf(list, old) : -1;
        boolean there = indexOf(list, button) >= 0;
        if (at >= 0 && there) list.remove(at);
        else if (at >= 0) list.set(at, button);
        else if (!there) list.add(button);
    }
}
