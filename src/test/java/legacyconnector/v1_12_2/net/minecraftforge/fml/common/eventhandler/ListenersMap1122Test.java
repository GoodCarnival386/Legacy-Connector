package legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Forge's private map from a registered object to its handlers' entries, which mods read and edit by reflection. */
class ListenersMap1122Test {
    @Cancelable
    public static class Poked extends Event {}

    public static final class Receiver {
        final List<Event> got = new ArrayList<>();

        @SubscribeEvent public void poke(Poked event) {
            got.add(event);
        }
    }

    @BeforeAll
    static void paths(@TempDir java.nio.file.Path gameDir) {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir);
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static Object read(Object of, Class<?> owner, String name) throws Exception {
        var f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(of);
    }

    @Test
    @SuppressWarnings("unchecked")
    void theMapHoldsTheHandlersAndEditingItChangesNoDispatch() throws Exception {
        EventBus bus = new EventBus();
        Receiver receiver = new Receiver();
        bus.register(receiver);
        Map<Object, ArrayList<IEventListener>> map = (Map<Object, ArrayList<IEventListener>>) (Object) read(bus, EventBus.class, "listeners");

        assertTrue(map.containsKey(receiver));
        assertEquals(1, map.get(receiver).size());
        ASMEventHandler handler = assertInstanceOf(ASMEventHandler.class, map.get(receiver).get(0));
        assertInstanceOf(ModContainer.class, read(handler, ASMEventHandler.class, "owner"));
        assertNotNull(read(handler, ASMEventHandler.class, "subInfo"));
        assertInstanceOf(IEventListener.class, read(handler, ASMEventHandler.class, "handler"));
        assertEquals("ASM: " + receiver + " poke(L" + Poked.class.getName().replace('.', '/') + ";)V",
                read(handler, ASMEventHandler.class, "readable"));

        map.remove(receiver);
        bus.register(new Receiver()); // brings the map up to date
        assertFalse(map.containsKey(receiver));
        Poked first = new Poked();
        bus.post(first);
        assertEquals(List.of(first), receiver.got);

        // Forge's unregister goes by the map: without an entry it returns at once
        bus.unregister(receiver);
        Poked second = new Poked();
        bus.post(second);
        assertEquals(List.of(first, second), receiver.got);

        Receiver other = new Receiver();
        bus.register(other);
        assertSame(map, read(bus, EventBus.class, "listeners"));
        assertEquals(1, map.get(other).size());
        bus.unregister(other);
        assertFalse(map.containsKey(other));
        bus.post(new Poked());
        assertEquals(List.of(), other.got);
    }
}
