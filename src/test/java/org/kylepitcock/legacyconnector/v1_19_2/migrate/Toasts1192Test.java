package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.junit.jupiter.api.Test;

/** 1.18.2-1.19.2 toast slots of a mod's own toast component (ToastControl): the array, the lookup vanilla's getToast makes, the stand-in's fade. */
class Toasts1192Test {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() {
        // Toast.Visibility holds sound events
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private record TestToast(Object token) implements Toast {
        @Override
        public Visibility render(GuiGraphics graphics, ToastComponent component, long time) {
            return Visibility.SHOW;
        }

        @Override
        public Object getToken() {
            return token;
        }
    }

    @Test
    void eachComponentHasItsOwnFiveSlots() {
        ToastComponent a = new ToastComponent(null);
        ToastComponent b = new ToastComponent(null);
        ToastInstance1192<?>[] slots = Toasts1192.visible(a);
        assertEquals(5, slots.length);
        assertSame(slots, Toasts1192.visible(a), "the same array on every read: the mod writes into it");
        assertEquals(false, slots == Toasts1192.visible(b));
    }

    @Test
    void getToastFindsAToastInALegacySlot() {
        ToastComponent c = new ToastComponent(null);
        assertNull(Toasts1192.find(c, TestToast.class, "x"), "no legacy slots read yet");
        TestToast shown = new TestToast("recipes");
        Toasts1192.visible(c)[2] = new ToastInstance1192<>(c, shown);
        assertSame(shown, Toasts1192.find(c, TestToast.class, "recipes"));
        assertNull(Toasts1192.find(c, TestToast.class, "other"));
        java.util.Arrays.fill(Toasts1192.visible(c), null); // the mod's clear()
        assertNull(Toasts1192.find(c, TestToast.class, "recipes"));
    }

    @Test
    void theInstanceFadesInAndOutOverSixHundredMilliseconds() {
        ToastInstance1192<TestToast> i = new ToastInstance1192<>(new ToastComponent(null), new TestToast("t"));
        i.animationTime = 1000L;
        assertEquals(0.0F, i.getVisibility(1000L));
        assertEquals(0.25F, i.getVisibility(1300L), 1e-6);
        assertEquals(1.0F, i.getVisibility(2000L));
        i.visibility = Toast.Visibility.HIDE;
        assertEquals(0.75F, i.getVisibility(1300L), 1e-6);
    }
}
