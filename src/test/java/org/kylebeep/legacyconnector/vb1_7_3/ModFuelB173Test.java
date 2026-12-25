package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.vb1_7_3.net.minecraft.src.BaseMod;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The game's furnaces ask the mods' {@code AddFuel}. */
class ModFuelB173Test {
    @BeforeAll static void bootstrap() throws Exception { FurnaceAndHoeB173Test.bootstrap(); }

    static class Broken extends BaseMod {
        @Override public String Version() { return "1"; }
        @Override public int AddFuel(int id) { throw new IllegalStateException("fixture"); }
    }

    static class Fuel extends BaseMod {
        @Override public String Version() { return "1"; }
        @Override public int AddFuel(int id) { return id == 287 ? 77 : id == 263 ? 5 : 0; } // string, coal
    }

    @SuppressWarnings("unchecked")
    @Test void aModsFuelBurnsAndTheGamesOwnFuelKeepsItsTime() throws Exception {
        var field = ContentB173.class.getDeclaredField("MODS");
        field.setAccessible(true);
        var mods = (java.util.Collection<BaseMod>) field.get(null);
        var broken = new Broken();
        var fuel = new Fuel();
        mods.add(broken);
        mods.add(fuel);
        try {
            assertEquals(77, ItemEventsB173.burnTime(new ItemStack(Items.STRING), 0));
            assertEquals(1600, ItemEventsB173.burnTime(new ItemStack(Items.COAL), 1600));
            assertEquals(0, ItemEventsB173.burnTime(new ItemStack(Items.IRON_INGOT), 0));
            assertEquals(0, ItemEventsB173.burnTime(ItemStack.EMPTY, 0));
        } finally {
            mods.remove(broken);
            mods.remove(fuel);
        }
    }

    private static final class Unusable {
        static final Object VALUE = java.util.Objects.requireNonNull(null, "not there");
    }

    static class Dead extends BaseMod {
        int fuels, ticks;
        @Override public String Version() { return "1"; }
        @Override public int AddFuel(int id) { fuels++; return Unusable.VALUE.hashCode(); }
        @Override public void OnTickInGame(legacyconnector.vb1_7_3.net.minecraft.server.MinecraftServer server) { ticks++; Unusable.VALUE.hashCode(); }
    }

    /** The class initializer of something the callback uses threw: the callback is not called again, for a fuel or on a server tick. */
    @SuppressWarnings("unchecked")
    @Test void aCallbackThatCanNeverWorkIsCalledOnce() throws Exception {
        var field = ContentB173.class.getDeclaredField("MODS");
        field.setAccessible(true);
        var mods = (java.util.Collection<BaseMod>) field.get(null);
        var dead = new Dead();
        mods.add(dead);
        ContentB173.setTickHook(dead, true, false, false);
        try {
            for (int i = 0; i < 3; i++) {
                ContentB173.fuel(287);
                ContentB173.serverTick(null, true);
            }
            assertEquals(1, dead.fuels);
            assertEquals(1, dead.ticks);
        } finally {
            ContentB173.setTickHook(dead, false, false, false);
            mods.remove(dead);
        }
    }
}
