package org.kylebeep.legacyconnector.vb1_7_3;

import java.util.List;
import legacyconnector.vb1_7_3.org.lwjgl.input.Keyboard;
import legacyconnector.vb1_7_3.org.lwjgl.input.Mouse;

/**
 * The mouse and key events of an open window for the mods' {@code OnTickInGUI}. In Beta that hook ran every frame and the screen took its events once a
 * tick, so a hook that polled {@code Mouse.next()} or {@code Keyboard.next()} (the pointer is over its list, its search box has the focus) got them first
 * and the screen never saw them. Here the game hands an event out when it happens: while the hook polled in its last turn, the client holds the event back
 * from the window and the hook finds it in its next turn; otherwise the window has it and the hook reads it as the last event only.
 */
public final class HookInputB173 {
    /** {@code x}, {@code y} in window pixels from the bottom left; {@code button} -1 for the wheel ({@code wheel}: 120 a notch); {@code held}: kept from the window. */
    public record MouseEvent(int x, int y, int button, boolean state, int wheel, boolean held) {}
    /** An LWJGL 2 key code with the character it typed. */
    public record KeyEvent(int key, boolean state, char character, boolean held) {}
    /** Which events the hook polled for. */
    public record Polled(boolean mouse, boolean keys) {}

    private HookInputB173() {}

    public static Polled run(List<Object> events, Runnable hook) {
        for (Object event : events) {
            if (event instanceof KeyEvent k) {
                if (k.held()) Keyboard.mcc$queueEvent(k.key(), k.state(), k.character());
                else Keyboard.mcc$setEvent(k.key(), k.state(), k.character());
            }
        }
        boolean[] keys = {false};
        boolean mouse = Mouse.mcc$turn(events.stream().filter(e -> e instanceof MouseEvent m && m.held()).map(MouseEvent.class::cast)
                .map(m -> new int[] {m.x(), m.y(), m.button(), m.state() ? 1 : 0, m.wheel()}).toList(), () -> keys[0] = Keyboard.mcc$turn(hook));
        return new Polled(mouse, keys[0]);
    }
}
