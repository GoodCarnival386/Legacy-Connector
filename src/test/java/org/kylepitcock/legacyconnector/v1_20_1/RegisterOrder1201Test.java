package org.kylepitcock.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.Bootstrap;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Translated handlers see the mob effect register event after every handler had the block event (Forge 1.20.1's order); other registries keep
 * NeoForge's order.
 */
class RegisterOrder1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @BeforeEach
    void reset() {
        RegisterOrder1201.reset();
    }

    @Test
    void mobEffectsComeAfterEveryHandlersBlockEvent() {
        List<String> seen = new ArrayList<>();
        Consumer<Event> a = RegisterOrder1201.ordered(e -> seen.add("a:" + ((RegisterEvent) e).getRegistryKey().location().getPath()));
        Consumer<Event> b = RegisterOrder1201.ordered(e -> seen.add("b:" + ((RegisterEvent) e).getRegistryKey().location().getPath()));
        // NeoForge's order, each event to both handlers
        for (var key : List.of(Registries.ATTRIBUTE, Registries.SOUND_EVENT, Registries.FLUID, Registries.MOB_EFFECT, Registries.BLOCK, Registries.ITEM)) {
            RegisterEvent event = RegisterOrder1201.newEvent(key);
            a.accept(event);
            b.accept(event);
        }
        assertEquals(List.of("a:attribute", "b:attribute", "a:sound_event", "b:sound_event", "a:fluid", "b:fluid", "a:block", "b:block",
                "a:mob_effect", "b:mob_effect", "a:item", "b:item"), seen);
    }

    @Test
    void otherEventsPassThrough() {
        List<Event> seen = new ArrayList<>();
        Consumer<Event> listener = RegisterOrder1201.ordered(seen::add);
        Event plain = new Event() {};
        listener.accept(plain);
        assertEquals(List.of(plain), seen);
    }
}
