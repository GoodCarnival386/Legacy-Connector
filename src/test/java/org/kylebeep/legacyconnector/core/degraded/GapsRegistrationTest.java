package org.kylebeep.legacyconnector.core.degraded;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** A subscriber of NeoForge's bus is a suspect only when its class was registered; a listener added in code is judged by the event alone. */
class GapsRegistrationTest {
    private static final String EVENT = "net/neoforged/neoforge/event/tick/PlayerTickEvent";

    private static class Subscriber {}

    private static class Statics {}

    private static Gaps.Hook hook(String owner, String kind) {
        return new Gaps.Hook(owner, "onTick", "(L" + EVENT + ";)V", kind, EVENT, "testmod");
    }

    @AfterEach
    void reset() {
        Gaps.reset();
    }

    @Test
    void aClassNeverRegisteredIsNotSuspected() {
        Gaps.add(hook(Subscriber.class.getName().replace('.', '/'), "listener"));
        Gaps.add(hook("test/ClientEvents", "listener"));
        // registered as a class only: its instance methods are no listeners
        Gaps.add(hook(Statics.class.getName().replace('.', '/'), "listener"));
        Gaps.registered(Statics.class);
        Gaps.add(hook("test/AddedInCode", "consumer"));
        Gaps.registered(new Subscriber());
        Gaps.registrationRead();
        Gaps.posted(EVENT);
        List<String> suspects = Gaps.compare(key -> false).findings().stream().map(f -> f.hook().owner()).sorted().toList();
        assertEquals(List.of(Subscriber.class.getName().replace('.', '/'), "test/AddedInCode").stream().sorted().toList(), suspects);
    }
}
