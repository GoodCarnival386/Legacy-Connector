package legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.util.IntIdentityHashBiMap;
import legacyconnector.v1_12_2.net.minecraft.util.registry.RegistryNamespaced;
import org.junit.jupiter.api.Test;

/** The id map of a legacy registry: an {@code IntIdentityHashBiMap} mods reach into, and what it answers. */
class RegistryIdMapTest {
    static class Registry extends RegistryNamespaced<String, Object> {
        IntIdentityHashBiMap<Object> ids() {
            return underlyingIntegerMap;
        }
    }

    @Test
    void anObjectWithoutAnIdGetsTheLowestFreeOne() throws Exception {
        assertEquals(IntIdentityHashBiMap.class, RegistryNamespaced.class.getDeclaredField("underlyingIntegerMap").getType());
        Registry r = new Registry();
        Object a = new Object(), b = new Object(), c = new Object(), d = new Object();
        r.register(5, "a", a);
        r.putObject("b", b);
        assertEquals(0, r.getIDForObject(b));
        assertNull(r.getObjectById(3));
        assertEquals(-1, r.getIDForObject(c));
        r.ids().put(c, 7); // what a mod did to swap an item
        assertSame(c, r.getObjectById(7));
        r.putObject("d", d);
        assertEquals(1, r.getIDForObject(d));
    }

    /** A mod of 1.9.4 registers its sounds with the id -1: Forge's registries gave such an entry the lowest free id. */
    @Test
    void aNegativeIdAsksForTheLowestFreeOne() {
        Registry r = new Registry();
        Object a = new Object(), b = new Object(), c = new Object();
        r.register(4, "a", a);
        r.register(-1, "b", b);
        r.register(-1, "c", c);
        assertEquals(0, r.getIDForObject(b));
        assertEquals(1, r.getIDForObject(c));
        assertSame(b, r.getObject("b"));
    }

    @Test
    void oneObjectUnderTwoIds() {
        Registry r = new Registry();
        Object a = new Object();
        r.register(1, "a", a);
        r.register(2, "b", a);
        assertSame(a, r.getObjectById(1));
        assertSame(a, r.getObjectById(2));
    }

    @Test
    void anObjectWhoseIdWasTakenKeepsItThroughAGrowth() {
        Registry r = new Registry();
        Object a = new Object(), b = new Object();
        r.register(1, "a", a);
        r.register(1, "b", b);
        assertSame(b, r.getObjectById(1));
        for (int i = 2; i < 302; i++) r.register(i, "k" + i, new Object());
        assertEquals(1, r.getIDForObject(a));
        assertEquals(1, r.getIDForObject(b));
    }
}
