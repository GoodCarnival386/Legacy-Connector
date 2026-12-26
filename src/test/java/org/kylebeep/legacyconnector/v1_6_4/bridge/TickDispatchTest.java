package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import legacyconnector.v1_6_4.cpw.mods.fml.common.IScheduledTickHandler;
import legacyconnector.v1_6_4.cpw.mods.fml.common.ITickHandler;
import legacyconnector.v1_6_4.cpw.mods.fml.common.TickType;
import legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side;
import org.junit.jupiter.api.Test;

class TickDispatchTest {
    private static class Recorder implements ITickHandler {
        final EnumSet<TickType> wanted;
        final List<String> calls = new ArrayList<>();

        Recorder(TickType... wanted) {
            this.wanted = EnumSet.copyOf(List.of(wanted));
        }

        @Override
        public void tickStart(EnumSet<TickType> type, Object... tickData) {
            calls.add("start " + type + (tickData.length > 0 ? " " + tickData[0] : ""));
        }

        @Override
        public void tickEnd(EnumSet<TickType> type, Object... tickData) {
            calls.add("end " + type + (tickData.length > 0 ? " " + tickData[0] : ""));
        }

        @Override
        public EnumSet<TickType> ticks() {
            return wanted;
        }

        @Override
        public String getLabel() {
            return "recorder";
        }
    }

    /** FML 2's client gave a world tick as (render time, game, world), its server as (world): IC2 1.103 reads the third value in its client build. */
    @Test
    void aClientBuildOf125FindsTheWorldInTheThirdPlace() {
        List<Object> seen = new ArrayList<>();
        class Reader extends Recorder {
            final int place;

            Reader(int place) {
                super(TickType.WORLD, TickType.RENDER);
                this.place = place;
            }

            @Override
            public void tickStart(EnumSet<TickType> type, Object... tickData) {
                seen.add(type.contains(TickType.WORLD) ? tickData[place] : tickData.length + " value");
            }
        }
        TickDispatch d = new TickDispatch();
        d.add(new Reader(2), Side.SERVER, true);
        d.add(new Reader(0), Side.SERVER);
        d.fire(Side.SERVER, TickType.WORLD, false, "world");
        d.fire(Side.SERVER, TickType.RENDER, false, 0.5F);
        assertEquals(List.of("world", "world", "1 value", "1 value"), seen);
    }

    private static final class Broken {
        static final Object VALUE = java.util.Objects.requireNonNull(null, "not there");
    }

    /** The class initializer of something the handler uses threw: every later tick would throw too. Any other failure keeps the handler. */
    @Test
    void aHandlerThatCanNeverWorkIsCalledOnce() {
        TickDispatch d = new TickDispatch();
        int[] calls = {0, 0};
        d.add(new org.example.oldmod.OldTickHandler(() -> {
            calls[0]++;
            Broken.VALUE.hashCode();
        }), Side.SERVER);
        d.add(new org.example.oldmod.OldTickHandler(() -> {
            calls[1]++;
            throw new IllegalStateException("now and then");
        }), Side.SERVER);
        for (int i = 0; i < 5; i++) d.fire(Side.SERVER, TickType.SERVER, true);
        assertEquals(1, calls[0]);
        assertEquals(5, calls[1]);
    }

    /** What a mod does with FML's private list to be called first: finds its handler behind the wrapper, puts it in front and sets the new list. */
    @Test
    void aReplacedListChangesTheCallingOrderOfItsSideOnly() throws Exception {
        TickDispatch d = new TickDispatch();
        List<String> order = new ArrayList<>();
        class Named extends Recorder {
            final String name;

            Named(String name) {
                super(TickType.CLIENT, TickType.SERVER);
                this.name = name;
            }

            @Override
            public void tickStart(EnumSet<TickType> type, Object... tickData) {
                order.add(name);
            }
        }
        Named a = new Named("a");
        Named b = new Named("b");
        Named s = new Named("s");
        d.add(a, Side.CLIENT);
        d.add(s, Side.SERVER);
        d.add(b, Side.CLIENT);
        List<IScheduledTickHandler> list = d.list(Side.CLIENT);
        java.lang.reflect.Field wrapped = legacyconnector.v1_6_4.cpw.mods.fml.common.SingleIntervalHandler.class.getDeclaredField("wrapped");
        wrapped.setAccessible(true);
        assertEquals(b, wrapped.get(list.get(1)));
        d.replace(Side.CLIENT, List.of(list.get(1), list.get(0)));
        d.fire(Side.CLIENT, TickType.CLIENT, false);
        d.fire(Side.SERVER, TickType.SERVER, false);
        assertEquals(List.of("b", "a", "s"), order);
        d.replace(Side.CLIENT, List.of(list.get(1)));
        assertEquals(2, d.size());
    }

    @Test
    void handlersGetOnlyTheirTicksOnTheirSide() {
        TickDispatch d = new TickDispatch();
        Recorder server = new Recorder(TickType.SERVER, TickType.WORLD);
        Recorder client = new Recorder(TickType.CLIENT);
        d.add(server, Side.SERVER);
        d.add(client, Side.CLIENT);
        d.fire(Side.SERVER, TickType.SERVER, false);
        d.fire(Side.SERVER, TickType.SERVER, true);
        d.fire(Side.SERVER, TickType.WORLD, false, "overworld");
        d.fire(Side.SERVER, TickType.PLAYER, false, "steve");
        d.fire(Side.CLIENT, TickType.CLIENT, false);
        d.fire(Side.SERVER, TickType.CLIENT, false);
        assertEquals(List.of("start [SERVER]", "end [SERVER]", "start [WORLD] overworld"), server.calls);
        assertEquals(List.of("start [CLIENT]"), client.calls);
    }

    @Test
    void wantsReflectsTheRegisteredTypesAndSides() {
        TickDispatch d = new TickDispatch();
        d.add(new Recorder(TickType.RENDER), Side.CLIENT);
        assertTrue(d.wants(Side.CLIENT, TickType.RENDER));
        assertFalse(d.wants(Side.SERVER, TickType.RENDER));
        assertFalse(d.wants(Side.CLIENT, TickType.WORLD));
        assertFalse(d.wants(Side.CLIENT, null));
    }

    @Test
    void scheduledHandlersRunEveryNthGameTick() {
        TickDispatch d = new TickDispatch();
        int[] spacing = {3};
        List<Integer> ran = new ArrayList<>();
        int[] tick = {0};
        IScheduledTickHandler h = new IScheduledTickHandler() {
            @Override
            public int nextTickSpacing() {
                return spacing[0];
            }

            @Override
            public void tickStart(EnumSet<TickType> type, Object... tickData) {
                ran.add(tick[0]);
            }

            @Override
            public void tickEnd(EnumSet<TickType> type, Object... tickData) {
            }

            @Override
            public EnumSet<TickType> ticks() {
                return EnumSet.of(TickType.SERVER);
            }

            @Override
            public String getLabel() {
                return "scheduled";
            }
        };
        d.add(h, Side.SERVER);
        assertTrue(d.wants(Side.SERVER, null));
        for (tick[0] = 1; tick[0] <= 9; tick[0]++) {
            d.beginGameTick(Side.SERVER);
            d.fire(Side.SERVER, TickType.SERVER, false);
        }
        assertEquals(List.of(1, 4, 7), ran);
    }

    @Test
    void aFailingHandlerDoesNotStopTheOthers() {
        TickDispatch d = new TickDispatch();
        Recorder after = new Recorder(TickType.SERVER);
        d.add(new Recorder(TickType.SERVER) {
            @Override
            public void tickStart(EnumSet<TickType> type, Object... tickData) {
                throw new IllegalStateException("boom");
            }
        }, Side.SERVER);
        d.add(after, Side.SERVER);
        d.fire(Side.SERVER, TickType.SERVER, false);
        assertEquals(List.of("start [SERVER]"), after.calls);
    }

    @Test
    void partnerTicks() {
        assertEquals(EnumSet.of(TickType.WORLDLOAD), TickType.WORLD.partnerTicks());
        assertTrue(TickType.SERVER.partnerTicks().isEmpty());
    }
}
