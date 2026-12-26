package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A mod whose loading stopped somewhere lacks names it did not give up: the world is asked about them ({@link WorldQuestion#failed}). */
class IncompleteModTest {
    private final LegacyModRecord mod = mod("1.12.2", "icmod"), other = mod("1.12.2", "icother"), older = mod("1.7.10", "icolder");

    private static LegacyModRecord mod(String version, String id) {
        var meta = new JsonObject();
        meta.addProperty("modernId", id);
        return new LegacyModRecord(version, id, "example.Main", null, null, meta);
    }

    @BeforeEach
    @AfterEach
    void forget() {
        LegacyLifecycle.forgetIncomplete();
    }

    @Test
    void aModThatStoppedInALaterStepIsNotComplete() {
        for (String step : new String[] {"preInit", "init", "imc", "postInit", "loadComplete"}) {
            LegacyLifecycle.forgetIncomplete();
            LegacyLifecycle.phase(List.of(mod, other), step, m -> {
                if (m == mod) throw new IllegalStateException("test");
            });
            assertTrue(LegacyLifecycle.isIncomplete(mod), step);
            assertTrue(WorldQuestion.failed("icmod"), step);
            assertFalse(LegacyLifecycle.isIncomplete(other), step);
            assertFalse(WorldQuestion.failed("icother"), step);
        }
    }

    /** A mod whose preInit threw hears no server start (its fields are empty), one that stopped later does. */
    @Test
    void onlyAModWithoutContentIsDisabled() {
        assertFalse(LegacyLifecycle.isDisabled(mod));
        LegacyLifecycle.phase(List.of(mod), "preInit", m -> {
            throw new IllegalStateException("test");
        });
        LegacyLifecycle.phase(List.of(other), "postInit", m -> {
            throw new IllegalStateException("test");
        });
        assertTrue(LegacyLifecycle.isDisabled(mod));
        assertFalse(LegacyLifecycle.isDisabled(other));
    }

    /** The question does not say of such a mod that its installed version has given the names up. */
    @Test
    void theQuestionNamesAModThatLoadedPartly() {
        LegacyLifecycle.phase(List.of(mod, other), "init", m -> {
            if (m == mod) throw new IllegalStateException("test");
        });
        String partly = asked("icmod:pipe");
        assertTrue(partly.contains("Mods that did not load completely (do not continue if you want to keep their content):\n- icmod: pipe"), partly);
        assertFalse(partly.contains("No longer in the installed version"), partly);
        String removed = asked("icother:pipe");
        assertFalse(removed.contains("did not load completely"), removed);
        LegacyLifecycle.forgetIncomplete();
        LegacyLifecycle.phase(List.of(mod), "preInit", m -> {
            throw new IllegalStateException("test");
        });
        String failed = asked("icmod:pipe");
        assertTrue(failed.contains("Mods that are there but did not load (do not continue"), failed);
    }

    private static String asked(String name) {
        WorldQuestion.begin();
        WorldQuestion.gone("item", name);
        return WorldQuestion.take().message(false).getString();
    }

    /** A handler of a registry event that throws is only logged: the rest of what it registers is missing. */
    @Test
    void aModWhoseHandlerThrewWhileLoadingIsNotComplete() throws Exception {
        mod.platformData = new Object();
        var field = LegacyMods.class.getDeclaredField("MODS");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var mods = (List<LegacyModRecord>) field.get(null);
        mods.add(mod);
        try {
            var bus = new org.kylebeep.legacyconnector.core.event.ReflectiveEventBus("test", new Adapter(mod.platformData));
            bus.register(new Handler());
            bus.post(new Event());
            assertFalse(LegacyLifecycle.isIncomplete(mod), "the game runs: nothing is registered any more");
            LegacyLifecycle.loading(true);
            bus.post(new Event());
            assertTrue(LegacyLifecycle.isIncomplete(mod));
            assertTrue(WorldQuestion.failed("icmod"));
        } finally {
            mods.remove(mod);
        }
    }

    /** Its container is there, but what it attaches may not be: its data on players is kept like a missing mod's. */
    @Test
    @SuppressWarnings("unchecked")
    void aModThatFailedIsMissingForWhatItAttaches() throws Exception {
        var field = LegacyMods.class.getDeclaredField("MODS");
        field.setAccessible(true);
        var mods = (List<LegacyModRecord>) field.get(null);
        mods.add(mod);
        try {
            assertTrue(AbsentModData.installed("icmod"));
            LegacyLifecycle.phase(List.of(mod), "init", m -> {
                throw new IllegalStateException("test");
            });
            assertFalse(AbsentModData.installed("icmod"));
            // and a block entity, chunk or stack writes back what it has no provider of that mod for
            var saved = new net.minecraft.nbt.CompoundTag();
            saved.putString("icmod:data", "kept");
            saved.putString("icother:data", "dropped as Forge dropped it");
            var dispatcher = new legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.CapabilityDispatcher(java.util.Map.of(), List.of());
            dispatcher.mcc$load(saved);
            var written = dispatcher.serializeNBT();
            assertTrue(written.contains("icmod:data"));
            assertFalse(written.contains("icother:data"));
        } finally {
            mods.remove(mod);
        }
    }

    /** The registry event is one post for all mods: an assertion in one mod's handler must not keep it from the next mod's. */
    @Test
    void anErrorInOneHandlerDoesNotEndTheEventWhileLoading() {
        var bus = new org.kylebeep.legacyconnector.core.event.ReflectiveEventBus("test", new Adapter(new Object()));
        int[] heard = {0};
        bus.register(new Asserting());
        bus.register(new Counting(heard));
        LegacyLifecycle.loading(true);
        try {
            bus.post(new Event());
            assertTrue(heard[0] == 1);
        } finally {
            LegacyLifecycle.loading(false);
        }
        org.junit.jupiter.api.Assertions.assertThrows(AssertionError.class, () -> bus.post(new Event()), "in a running game it ends the game as before");
    }

    public static class Asserting {
        @Subscribe
        public void on(Event event) {
            throw new AssertionError("test");
        }
    }

    public static class Counting {
        private final int[] heard;

        Counting(int[] heard) {
            this.heard = heard;
        }

        @Subscribe
        public void on(Event event) {
            heard[0]++;
        }
    }

    public static class Event {}

    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
    public @interface Subscribe {}

    public static class Handler {
        @Subscribe
        public void on(Event event) {
            throw new IllegalStateException("test");
        }
    }

    private record Adapter(Object token) implements org.kylebeep.legacyconnector.core.event.ReflectiveEventBus.Adapter {
        @Override
        public Class<? extends java.lang.annotation.Annotation> subscribeAnnotation() {
            return Subscribe.class;
        }

        @Override
        public Class<?> eventBaseClass() {
            return Event.class;
        }

        @Override
        public int priority(java.lang.annotation.Annotation subscribe) {
            return 0;
        }

        @Override
        public boolean receiveCanceled(java.lang.annotation.Annotation subscribe) {
            return false;
        }

        @Override
        public boolean isCanceled(Object event) {
            return false;
        }

        @Override
        public Object currentOwnerToken() {
            return token;
        }
    }

    @Test
    void aVersionWhoseRegistryEventsStoppedHasNoCompleteMod() {
        LegacyPlatform platform = (LegacyPlatform) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {LegacyPlatform.class}, (p, m, args) -> {
            if (m.getName().equals("version")) return "1.12.2";
            throw new IllegalStateException("test");
        });
        LegacyLifecycle.registryEvents(List.of(platform));
        assertTrue(LegacyLifecycle.isIncomplete(mod));
        assertFalse(LegacyLifecycle.isIncomplete(older));
    }
}
