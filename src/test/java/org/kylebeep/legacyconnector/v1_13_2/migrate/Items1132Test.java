package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

class Items1132Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    public static class Slingshot extends BowItem implements Items1132.Ammo {
        public Slingshot() {
            super(new Properties());
        }

        @Override
        public boolean func_185058_h_(ItemStack stack) {
            return stack.is(Items.COBBLESTONE);
        }
    }

    /** An inventory with two numbered fields, as 1.13.2's furnace had four. */
    public static class Numbered extends SimpleContainer implements Menus1132.FieldGetter, Menus1132.FieldCounter {
        @Override
        public int func_174887_a_(int id) {
            return 10 + id;
        }

        @Override
        public int func_174890_g() {
            return 2;
        }
    }

    @Test
    void aBowSaysWhatItShoots() throws ReflectiveOperationException {
        var sling = Allocated.of(Slingshot.class);
        assertTrue(Items1132.isArrow(sling, new ItemStack(Items.COBBLESTONE)));
        assertFalse(Items1132.isArrow(sling, new ItemStack(Items.ARROW)));
        assertTrue(Items1132.isArrow(Items.BOW, new ItemStack(Items.SPECTRAL_ARROW)));
        assertFalse(Items1132.isArrow(Items.BOW, new ItemStack(Items.COBBLESTONE)));
    }

    @Test
    void aListenerHearsEveryField() {
        List<String> heard = new ArrayList<>();
        ContainerListener listener = new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {
            }

            @Override
            public void dataChanged(AbstractContainerMenu menu, int id, int value) {
                heard.add(id + "=" + value);
            }
        };
        Items1132.sendFields(listener, null, new Numbered());
        Items1132.sendFields(listener, null, new SimpleContainer(1));
        assertEquals(List.of("0=10", "1=11"), heard);
    }

    @Test
    void onlyFireAndBubblesLetALookThrough() {
        assertTrue(Items1132.isCollidable(Blocks.STONE));
        assertTrue(Items1132.isCollidable(Blocks.OAK_STAIRS));
        assertFalse(Items1132.isCollidable(Blocks.FIRE));
        assertFalse(Items1132.isCollidable(Blocks.BUBBLE_COLUMN));
    }

    @Test
    void aRuleIsSetByItsName() {
        var rules = new GameRules();
        Items1132.setGameRule(rules, "keepInventory", "true", null);
        Items1132.setGameRule(rules, "randomTickSpeed", "7", null);
        Items1132.setGameRule(rules, "randomTickSpeed", "seven", null);
        Items1132.setGameRule(rules, "noSuchRule", "true", null);
        assertTrue(World1132.gameRule(rules, "keepInventory"));
        assertFalse(World1132.gameRule(rules, "randomTickSpeed"));
        assertEquals(7, rules.getInt(GameRules.RULE_RANDOMTICKING));
    }
}
