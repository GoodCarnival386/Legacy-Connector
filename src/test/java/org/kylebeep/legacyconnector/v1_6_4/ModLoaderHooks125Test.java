package org.kylebeep.legacyconnector.v1_6_4;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_6_4.bridge.ModLoaderHooks125;

/** ModLoader 1.2.5's tick-hook rules and chunk random, on fake mods. */
class ModLoaderHooks125Test {
    @org.junit.jupiter.api.BeforeAll
    static void mc125On() {
        System.setProperty(org.kylebeep.legacyconnector.v1_6_4.bridge.Mc125Host.PROPERTY, "true"); // the loader sets it when it hosts a 1.2.5 jar
    }

    @org.junit.jupiter.api.AfterAll
    static void mc125Off() {
        System.clearProperty(org.kylebeep.legacyconnector.v1_6_4.bridge.Mc125Host.PROPERTY);
    }

    @Test
    void clockHooksRunOncePerWorldTickAndOthersEveryFrame() {
        ModLoaderHooks125.Hooks<String> hooks = new ModLoaderHooks125.Hooks<>();
        hooks.add("clock", true);
        hooks.add("frame", false);
        List<String> calls = new ArrayList<>();
        hooks.run(false, m -> calls.add(m));
        assertEquals(List.of("frame"), calls);
        hooks.run(true, m -> calls.add(m));
        assertEquals(List.of("frame", "clock", "frame"), calls);
    }

    private static final class Broken {
        static final Object VALUE = java.util.Objects.requireNonNull(null, "not there");
    }

    /** One mod's failure ended the frame for every mod after it and was logged each frame; a hook of a class that can never start is dropped. */
    @Test
    void aFailingHookLeavesTheOthersAloneAndADeadOneIsDropped() {
        for (boolean exact : new boolean[] {true, false}) {
            System.setProperty(org.kylebeep.legacyconnector.v1_6_4.bridge.Mc125Host.PROPERTY, String.valueOf(exact));
            ModLoaderHooks125.Hooks<String> hooks = new ModLoaderHooks125.Hooks<>();
            for (String mod : List.of("dead", "fails", "works")) hooks.add(mod, false);
            List<String> calls = new ArrayList<>();
            java.util.function.Predicate<String> call = m -> {
                calls.add(m);
                if (m.equals("dead")) Broken.VALUE.hashCode();
                if (m.equals("fails")) throw new IllegalStateException("now and then");
                return true;
            };
            hooks.run(true, call);
            hooks.runInTurns(call);
            hooks.runEach(m -> true, call::test);
            assertEquals(List.of("dead", "fails", "works", "fails", "works", "fails", "works"), calls);
        }
        System.setProperty(org.kylebeep.legacyconnector.v1_6_4.bridge.Mc125Host.PROPERTY, "true");
    }

    @Test
    void falseUnregistersAndNeverRunsAgain() {
        ModLoaderHooks125.Hooks<String> hooks = new ModLoaderHooks125.Hooks<>();
        hooks.add("once", false);
        hooks.add("always", false);
        List<String> calls = new ArrayList<>();
        hooks.run(true, m -> {
            calls.add(m);
            return !m.equals("once");
        });
        hooks.run(true, m -> {
            calls.add(m);
            return true;
        });
        assertEquals(List.of("once", "always", "always"), calls);
        assertFalse(hooks.contains("once"));
        assertEquals(1, hooks.size());
    }

    @Test
    void hookMayUnregisterItselfWhileRunning() {
        ModLoaderHooks125.Hooks<String> hooks = new ModLoaderHooks125.Hooks<>();
        hooks.add("a", false);
        hooks.add("b", false);
        hooks.run(true, m -> {
            hooks.remove("b");
            return true;
        });
        assertFalse(hooks.contains("b"));
    }

    @Test
    void chunkRandomIsDeterministicPerChunkAndSeed() {
        long a = ModLoaderHooks125.chunkRandom(42L, 3, -7).nextLong();
        // the value ModLoader 1.2.5's populateChunk bytecode gives (nextLong()/2*2+1 twice, then (cx*a + cz*b) ^ seed), computed independently
        assertEquals(-3401055855222692752L, a);
        assertEquals(a, ModLoaderHooks125.chunkRandom(42L, 3, -7).nextLong());
        assertTrue(a != ModLoaderHooks125.chunkRandom(42L, 4, -7).nextLong());
        assertTrue(a != ModLoaderHooks125.chunkRandom(43L, 3, -7).nextLong());
    }
}
