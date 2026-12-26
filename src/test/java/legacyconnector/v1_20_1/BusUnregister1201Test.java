package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import org.junit.jupiter.api.Test;

/**
 * {@code unregister} takes off what the mod registered, also where the layer put listeners of its own on the bus in its place. Forge's bus (event bus 4.0 to
 * 6.0.5) kept every listener under the object given to {@code register} or {@code addListener} and removed all of them.
 */
class BusUnregister1201Test {
    public static class Ping extends Event {}

    public static class Typed extends legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.GenericEvent<String> {
        public Typed() {
            super(String.class);
        }
    }

    /** NeoForge's bus refuses an object whose parent has handlers, so the layer adds one listener per method. */
    public static class Parent {
        int parent;

        @SubscribeEvent
        public void parent(Ping event) {
            parent++;
        }
    }

    public static class Notice extends Parent {
        final IEventBus bus;
        final boolean once;
        int told;

        Notice(IEventBus bus, boolean once) {
            this.bus = bus;
            this.once = once;
        }

        @SubscribeEvent
        public void tell(Ping event) {
            told++;
            if (once) ForgeApi1201.busUnregister(bus, this);
        }
    }

    private static IEventBus bus() {
        return BusBuilder.builder().build();
    }

    @Test
    void anObjectWithAListenerPerMethodIsGoneAndMayComeBack() {
        IEventBus bus = bus();
        Notice notice = new Notice(bus, false);
        ForgeApi1201.busRegister(bus, notice);
        bus.post(new Ping());
        ForgeApi1201.busUnregister(bus, notice);
        bus.post(new Ping());
        assertEquals(1, notice.told);
        assertEquals(1, notice.parent);
        ForgeApi1201.busRegister(bus, notice);
        bus.post(new Ping());
        assertEquals(2, notice.told, "registered again: one listener, not two");
    }

    /** A notice that takes itself off in its own handler is told once. */
    @Test
    void aHandlerThatUnregistersItselfRunsOnce() {
        IEventBus bus = bus();
        Notice notice = new Notice(bus, true);
        ForgeApi1201.busRegister(bus, notice);
        for (int i = 0; i < 5; i++) bus.post(new Ping());
        assertEquals(1, notice.told);
    }

    @Test
    void onlyTheNamedBusAndObjectAreTouched() {
        IEventBus one = bus(), two = bus();
        Notice notice = new Notice(one, false), other = new Notice(one, false);
        ForgeApi1201.busRegister(one, notice);
        ForgeApi1201.busRegister(two, notice);
        ForgeApi1201.busRegister(one, other);
        ForgeApi1201.busUnregister(one, notice);
        one.post(new Ping());
        assertEquals(0, notice.told);
        assertEquals(1, other.told);
        two.post(new Ping());
        assertEquals(1, notice.told);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void aFilteredGenericListenerIsTakenOffByTheModsOwnConsumer() {
        IEventBus bus = bus();
        List<Object> got = new ArrayList<>();
        Consumer<Typed> handler = got::add;
        ForgeApi1201.busAddGenericListener(bus, String.class, EventPriority.NORMAL, false, Typed.class, handler);
        bus.post(new Typed());
        ForgeApi1201.busUnregister(bus, handler);
        bus.post(new Typed());
        assertEquals(1, got.size());
    }

    /** A translated mod's {@code addListener} sits behind the load guard; the mod unregisters the consumer it wrote. */
    @Test
    void aGuardedListenerIsTakenOffByTheModsOwnConsumer() {
        IEventBus bus = bus();
        List<Object> got = new ArrayList<>();
        Consumer<Ping> handler = got::add, guarded = e -> handler.accept(e);
        org.kylebeep.legacyconnector.v1_20_1.ScreenBackgrounds1201.addListener(bus, EventPriority.NORMAL, false, Ping.class, guarded, handler);
        bus.post(new Ping());
        ForgeApi1201.busUnregister(bus, handler);
        bus.post(new Ping());
        assertEquals(1, got.size());
    }
}
