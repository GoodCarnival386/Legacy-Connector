package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;

/**
 * Minecraft 1.18.2-1.19.2's toast slots: {@code ToastComponent.visible} was an array of five {@link ToastInstance1192}s, which a mod replacing the
 * component fills and draws itself (its {@code render(PoseStack)}, bridged to 1.21.1's {@code render(GuiGraphics)} by forward/1.19.2/mc-bridges.tsv).
 * 1.19.3 made it a list of slot ranges. The old field reads this per-component array (forward/1.19.2/mc-calls.tsv); vanilla's {@code getToast} also
 * looks in it (ToastComponentLegacySlotsMixin), as it did in the array, so recipe and system toasts still merge into the one already shown.
 */
public final class Toasts1192 {
    private Toasts1192() {}

    /** The 1.19.2 slot count. */
    public static final int SLOTS = 5;

    private static final Map<Object, ToastInstance1192<?>[]> VISIBLE = new WeakHashMap<>();

    /** {@code component.visible}: the component's slot array, made on first read. */
    public static ToastInstance1192<?>[] visible(Object component) {
        synchronized (VISIBLE) {
            return VISIBLE.computeIfAbsent(component, c -> new ToastInstance1192<?>[SLOTS]);
        }
    }

    /** The toast of {@code type} with {@code token} in the component's legacy slots, or null (none, or no legacy code ever read them). */
    @SuppressWarnings("unchecked")
    public static <T extends Toast> T find(ToastComponent component, Class<? extends T> type, Object token) {
        ToastInstance1192<?>[] slots;
        synchronized (VISIBLE) {
            slots = VISIBLE.get(component);
        }
        if (slots == null) return null;
        for (ToastInstance1192<?> slot : slots) {
            if (slot != null && type.isAssignableFrom(slot.getToast().getClass()) && slot.getToast().getToken().equals(token)) return (T) slot.getToast();
        }
        return null;
    }
}
