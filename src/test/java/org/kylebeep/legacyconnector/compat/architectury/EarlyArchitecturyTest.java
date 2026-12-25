package org.kylebeep.legacyconnector.compat.architectury;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import org.junit.jupiter.api.Test;

class EarlyArchitecturyTest {
    public static final class Ping extends Event {}

    public static final class Listener {
        final List<String> heard = new ArrayList<>();

        @SubscribeEvent
        public void on(Ping ping) {
            heard.add("annotated");
        }
    }

    public interface SomeMod {
        String getModId();

        String getName();

        java.util.Optional<String> getSources();
    }

    @Test
    void aModIsDescribedByWhatFmlFound() {
        var info = (net.neoforged.neoforgespi.language.IModInfo) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {net.neoforged.neoforgespi.language.IModInfo.class}, (p, method, args) -> method.getName().equals("getModId") ? "man" : "The Man");
        SomeMod mod = (SomeMod) EarlyArchitectury.modView(info, getClass().getClassLoader(), SomeMod.class.getName());
        assertEquals("man", mod.getModId());
        assertEquals("The Man", mod.getName());
        assertTrue(mod.getSources().isEmpty());
    }

    @Test
    void onlyHostedFabricModsBeforeTheModList() {
        assertTrue(EarlyArchitectury.tooEarly(false, "man"));
        assertFalse(EarlyArchitectury.tooEarly(true, "man"));
        assertFalse(EarlyArchitectury.tooEarly(false, ""));
    }

    @Test
    void whatIsRegisteredEarlyReachesTheModsBusOrTheFallback() {
        IEventBus early = EarlyArchitectury.bus("kept_mod");
        IEventBus stray = EarlyArchitectury.bus("kept_namespace");
        assertSame(early, EarlyArchitectury.bus("kept_mod"));
        Listener listener = new Listener();
        early.register(listener);
        early.addListener((Ping ping) -> listener.heard.add("lambda"));
        stray.addListener((Ping ping) -> listener.heard.add("stray"));

        IEventBus own = BusBuilder.builder().build(), fallback = BusBuilder.builder().build();
        EarlyArchitectury.bind(id -> id.equals("kept_mod") ? own : null, fallback);
        own.post(new Ping());
        assertEquals(List.of("annotated", "lambda"), listener.heard.stream().sorted().toList());
        listener.heard.clear();
        fallback.post(new Ping());
        assertEquals(List.of("stray"), listener.heard);
        // a mod that kept the object goes on using the real bus
        listener.heard.clear();
        early.addListener((Ping ping) -> listener.heard.add("late"));
        own.post(new Ping());
        assertTrue(listener.heard.contains("late"));
    }
}
