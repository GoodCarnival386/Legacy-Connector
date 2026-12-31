package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.CapabilityManager;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.CapabilityToken;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge 47's {@code CapabilityManager.get(String, boolean)}, which mods take by reflection to name a capability by its class. */
class CapabilityByName1201Test {
    interface Pollen {}

    interface Honey {}

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** The exact call of such a mod: an instance method of the manager that gives a Capability. */
    private static Capability<?> get(Class<?> type, boolean registering) throws Throwable {
        var method = CapabilityManager.class.getDeclaredMethod("get", String.class, boolean.class);
        method.setAccessible(true);
        var handle = MethodHandles.lookup().unreflect(method);
        return (Capability) handle.invokeExact(CapabilityManager.INSTANCE, type.getName().replace('.', '/'), registering);
    }

    @Test
    void theNameGivesTheOneCapability() throws Throwable {
        Capability<?> named = get(Pollen.class, false);
        assertEquals(Pollen.class.getName().replace('.', '/'), named.getName());
        assertSame(named, get(Pollen.class, false));
        assertSame(named, CapabilityManager.get(new CapabilityToken<Pollen>() {}));
    }

    @Test
    void registeringTellsWhoWaitsAndIsDoneOnce() throws Throwable {
        List<Capability<?>> told = new ArrayList<>();
        CapabilityManager.mcc$whenRegistered(Honey.class.getName(), told::add);
        get(Honey.class, false);
        assertEquals(List.of(), told);
        Capability<?> registered = get(Honey.class, true);
        assertEquals(List.of(registered), told);
        assertTrue(registered.isRegistered());
        assertThrows(IllegalArgumentException.class, () -> get(Honey.class, true));
    }
}
