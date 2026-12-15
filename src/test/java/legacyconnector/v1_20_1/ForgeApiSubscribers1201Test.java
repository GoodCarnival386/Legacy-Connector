package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.List;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.SubscribeEvent;
import org.junit.jupiter.api.Test;

/** Which methods a Forge-style {@code register} looks at ({@link ForgeApi1201#listenerCandidates}). */
class ForgeApiSubscribers1201Test {
    public static class Ping extends Event {}

    public static class Base {
        @SubscribeEvent
        public void inherited(Ping event) {}
    }

    public static class Subscriber extends Base {
        @SubscribeEvent
        public static void onPing(Ping event) {}

        // a private helper of a common subscriber class may name a client class (Forge never resolved it on a server)
        private static void clientOnly(Ping event) {}

        @SubscribeEvent
        public void onInstance(Ping event) {}
    }

    private static boolean has(List<Method> methods, String name) {
        return methods.stream().anyMatch(m -> m.getName().equals(name));
    }

    @Test
    void aClassIsReadThroughItsPublicMethodsOnly() {
        List<Method> methods = ForgeApi1201.listenerCandidates(Subscriber.class, true);
        assertTrue(has(methods, "onPing"));
        assertFalse(has(methods, "clientOnly"), "Forge's register(Class) took getMethods(): a private method is never resolved");
    }

    @Test
    void anObjectIsReadThroughTheDeclaredMethodsOfItsClassAndSupers() {
        List<Method> methods = ForgeApi1201.listenerCandidates(Subscriber.class, false);
        assertTrue(has(methods, "onInstance"));
        assertTrue(has(methods, "inherited"), "a superclass handler counts for an object");
        assertTrue(has(methods, "clientOnly"));
    }
}
