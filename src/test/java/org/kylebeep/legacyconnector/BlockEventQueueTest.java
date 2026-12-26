package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Array;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

/** The world's waiting block events are found by the names mods look them up with, as two lists (Recurrent Complex, KyleBeep/Legacy-Connector#770). */
class BlockEventQueueTest {
    @Test
    void a1710ModFindsTheQueueByItsName() throws Exception {
        lists(legacyconnector.v1_7_10.cpw.mods.fml.relauncher.ReflectionHelper
                .findField(legacyconnector.v1_7_10.net.minecraft.world.WorldServer.class, "field_147490_S").getType());
    }

    @Test
    void a1122ModFindsTheQueueByItsNames() throws Exception {
        for (String name : new String[] {"field_147490_S", "blockEventQueue"}) {
            lists(org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat
                    .getDeclaredField(legacyconnector.v1_12_2.net.minecraft.world.WorldServer.class, name).getType());
        }
    }

    /** The mod makes the array and its lists itself when it finds none. */
    private static void lists(Class<?> type) throws Exception {
        assertTrue(type.isArray());
        Class<?> list = type.getComponentType();
        assertEquals("ServerBlockEventList", list.getSimpleName());
        assertTrue(ArrayList.class.isAssignableFrom(list));
        assertEquals(1, list.getDeclaredConstructors().length);
        var made = list.getDeclaredConstructors()[0];
        made.setAccessible(true);
        Object two = Array.newInstance(list, 2);
        Array.set(two, 0, made.newInstance());
        assertEquals(0, ((ArrayList<?>) Array.get(two, 0)).size());
    }
}
