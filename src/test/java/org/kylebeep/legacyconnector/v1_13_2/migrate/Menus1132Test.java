package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.MenuType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What the game's own 1.13 containers are made with when a mod makes or extends one ({@link Menus1132}). */
class Menus1132Test {
    @BeforeAll
    static void game() throws Exception {
        GameForTests.boot();
    }

    /** A 1.13 furnace: burn time, burn time of the fuel, cook time, cook time of the item. */
    private static final class Furnace extends SimpleContainer implements Menus1132.FieldGetter, Menus1132.FieldSetter {
        final int[] numbers = {100, 1600, 40, 200};

        Furnace() {
            super(3);
        }

        @Override
        public int func_174887_a_(int id) {
            return numbers[id];
        }

        @Override
        public void func_174885_b(int id, int value) {
            numbers[id] = value;
        }
    }

    @Test
    void aFurnaceMenuReadsAndWritesTheFieldsOfTheInventory() {
        Furnace furnace = new Furnace();
        var data = Menus1132.fields(furnace);
        assertEquals(4, data.getCount());
        assertEquals(1600, data.get(1));
        data.set(2, 41);
        assertEquals(41, furnace.numbers[2]);
        assertEquals(0, Menus1132.fields(new SimpleContainer(3)).get(0), "an inventory without fields");
    }

    @Test
    void aChestOpensWithAsManyRowsAsItHas() {
        assertSame(MenuType.GENERIC_9x3, Menus1132.chestType(new SimpleContainer(27)));
        assertEquals(6, Menus1132.chestRows(new SimpleContainer(54)));
        assertSame(MenuType.GENERIC_9x6, Menus1132.chestType(new SimpleContainer(54)));
        assertSame(MenuType.GENERIC_9x1, Menus1132.chestType(new SimpleContainer(5)));
    }
}
