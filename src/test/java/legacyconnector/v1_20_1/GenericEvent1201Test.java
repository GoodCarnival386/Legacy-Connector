package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.GenericEvent;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import org.junit.jupiter.api.Test;

/** Forge's generic events on NeoForge's bus: delivered only to listeners of their type, as on Forge. */
class GenericEvent1201Test {
    public static class RegEvent<T> extends GenericEvent<T> {
        final String id;

        public RegEvent(Class<T> type, String id) {
            super(type);
            this.id = id;
        }
    }

    public static class Untyped extends GenericEvent<Object> {
    }

    @Test
    void theGuardComparesTheGenericTypeByName() {
        assertFalse(ForgeApi1201.genericMismatch(new RegEvent<>(String.class, "a"), "java.lang.String"));
        assertTrue(ForgeApi1201.genericMismatch(new RegEvent<>(Integer.class, "b"), "java.lang.String"));
        assertTrue(ForgeApi1201.genericMismatch(new Untyped(), "java.lang.Object"));
        assertFalse(ForgeApi1201.genericMismatch(new Object(), "java.lang.String"));
    }

    @Test
    void genericListenersGetOnlyTheirType() {
        IEventBus bus = BusBuilder.builder().build();
        List<String> got = new ArrayList<>();
        ForgeApi1201.<RegEvent<?>>busAddGenericListener(bus, String.class, EventPriority.NORMAL, false, (Class) RegEvent.class, e -> got.add(e.id));
        bus.post(new RegEvent<>(String.class, "string"));
        bus.post(new RegEvent<>(Integer.class, "integer"));
        assertEquals(List.of("string"), got);
    }
}
