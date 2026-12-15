package org.kylepitcock.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import legacyconnector.v1_20_1.ForgeApi1201;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.Round6Compat;
import org.junit.jupiter.api.Test;

class LoadGuard1201Test {
    public static final class ListenerEvent extends Event {}

    /** A registry freezing with objects of a translated mod's failed registration drops those (put on the mod) and keeps everyone else's for vanilla. */
    @Test
    void unregisteredObjectsOfATranslatedModAreLeftOutAndTheRestKeepVanillasFailure() {
        Object ofMod = new StringBuilder("translated");
        Object ofNative = new java.util.ArrayList<>();
        java.util.Set<Object> drop = LoadGuard1201.containUnregistered("minecraft:block", java.util.List.of(ofMod, ofNative),
                c -> c == StringBuilder.class ? "somemod" : null);
        org.junit.jupiter.api.Assertions.assertEquals(1, drop.size());
        org.junit.jupiter.api.Assertions.assertTrue(drop.contains(ofMod));
        org.junit.jupiter.api.Assertions.assertTrue(LoadGuard1201.failed().get("somemod").contains("built and never registered"));
    }

    @Test
    void nonEventTypeFallsBackToInferredListenerRegistration() {
        var bus = BusBuilder.builder().build();
        var seen = new ArrayList<ListenerEvent>();
        Consumer<ListenerEvent> listener = new Consumer<ListenerEvent>() {
            @Override
            public void accept(ListenerEvent event) {
                seen.add(event);
            }
        };
        ForgeApi1201.addListenerSafeTyped(bus, listener, String.class);

        var event = new ListenerEvent();
        bus.post(event);
        assertEquals(List.of(event), seen);
    }

    @Test
    void legacyEquipmentIterationCanIndexAnOriginalSixSlotCache() {
        EquipmentSlot[] slots = Round6Compat.legacyEquipmentSlots();
        assertEquals(List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET,
                EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD), List.of(slots));
        boolean[] visited = new boolean[6];
        for (EquipmentSlot slot : slots) visited[slot.ordinal()] = true;
        for (boolean visit : visited) assertTrue(visit);
        slots[0] = EquipmentSlot.BODY;
        assertSame(EquipmentSlot.MAINHAND, Round6Compat.legacyEquipmentSlots()[0]);
        assertTrue(List.of(EquipmentSlot.values()).contains(EquipmentSlot.BODY));
    }

    @Test
    void legacyEquipmentListenerDoesNotReceiveModernSlotsEvenWithContainmentDisabled() {
        for (boolean containment : List.of(false, true)) {
            var seen = new ArrayList<EquipmentSlot>();
            Consumer<LivingEquipmentChangeEvent> original = event -> seen.add(event.getSlot());
            var legacy = LoadGuard1201.legacyListener("test", original, containment);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                legacy.accept(new LivingEquipmentChangeEvent(null, slot, null, null));
            }
            assertEquals(List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET,
                    EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD), seen);
            assertSame(original, LoadGuard1201.guard(null, original));
        }
    }
}