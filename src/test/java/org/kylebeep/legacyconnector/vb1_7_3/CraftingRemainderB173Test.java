package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.vb1_7_3.net.minecraft.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a native crafting grid gets back for a Beta mod's item. */
class CraftingRemainderB173Test {
    private static class PlainItem extends Item {
        PlainItem() {
            super(31000 - 256);
            setMaxCount(1);
        }
    }

    private Item previous;
    private int[] mark;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        VanillaB173.init();
    }

    @BeforeEach
    void before() {
        previous = Item.ITEMS[31000];
        mark = ContentB173.mark();
    }

    @AfterEach
    void after() {
        ContentB173.release(mark);
        Item.ITEMS[31000] = previous;
    }

    @Test
    void theContainerComesBack() {
        var item = new PlainItem().setCraftingReturnItem(Item.ITEMS[325]);
        assertTrue(new ItemCallbacksB173(item).remainder().is(Items.BUCKET));
    }

    @Test
    void anItemWithoutOneIsUsedUp() {
        assertTrue(new ItemCallbacksB173(new PlainItem()).remainder().isEmpty());
    }

    @Test
    void theItemsOwnAnswerCounts() {
        var item = new PlainItem() {
            @Override
            public boolean hasCraftingReturnItem() {
                return true;
            }

            @Override
            public Item getCraftingReturnItem() {
                return Item.ITEMS[325];
            }
        };
        assertTrue(new ItemCallbacksB173(item).remainder().is(Items.BUCKET));
    }
}
