package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Set;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.junit.jupiter.api.Test;

/** The five events Forge 25 posted on the main bus and Forge 28 on the mods' own. */
class MainBus1132Test {
    @Test
    void onlyThoseOfA1132Mod() {
        for (Class<?> c : new Class<?>[] {RegisterColorHandlersEvent.Block.class, org.kylebeep.legacyconnector.v1_18_2.client.ModelRegistry1182.class}) {
            assertTrue(MainBus1132.moved("1.13.2", c.getName()));
            for (String newer : new String[] {"1.14.4", "1.16.5", "1.20.1", null}) assertFalse(MainBus1132.moved(newer, c.getName()));
        }
        assertFalse(MainBus1132.moved("1.13.2", FMLClientSetupEvent.class.getName()), "setup was on the mod's own bus in Forge 25 too");
    }

    /** A name the game no longer has, or an event that is no mod bus event any more, would make the rule do nothing. */
    @Test
    void theNamesAreModBusEvents() throws Exception {
        Field f = MainBus1132.class.getDeclaredField("EVENTS");
        f.setAccessible(true);
        for (Object name : (Set<?>) f.get(null)) {
            Class<?> c = Class.forName((String) name, false, getClass().getClassLoader());
            assertTrue(Event.class.isAssignableFrom(c) && IModBusEvent.class.isAssignableFrom(c), c.getName());
        }
    }

    /** A handler subscribed by the annotation of its class is kept by the loader; a listener a mod adds itself is moved here. Both know the same events. */
    @Test
    void theLoaderKnowsTheSameEvents() throws Exception {
        Field here = MainBus1132.class.getDeclaredField("EVENTS");
        here.setAccessible(true);
        Field loader = Class.forName("org.kylebeep.legacyconnector.loader.transform.ForgeBusDefault1201").getDeclaredField("MAIN_BUS_1132");
        loader.setAccessible(true);
        Set<String> names = new java.util.TreeSet<>();
        for (Object name : (Set<?>) loader.get(null)) names.add(((String) name).replace('/', '.'));
        assertEquals(new java.util.TreeSet<>((Set<?>) here.get(null)), names);
    }

    @Test
    void otherwiseTheBusStays() {
        assertSame(NeoForge.EVENT_BUS, MainBus1132.busOf(NeoForge.EVENT_BUS, ServerStartingEvent.class));
        assertSame(NeoForge.EVENT_BUS, MainBus1132.busOf(NeoForge.EVENT_BUS, RegisterColorHandlersEvent.Block.class), "no mod loads here");
        assertSame(NeoForge.EVENT_BUS, MainBus1132.busOf(NeoForge.EVENT_BUS, null));
    }
}
