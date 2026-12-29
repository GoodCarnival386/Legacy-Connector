package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.ItemList;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;
import legacyconnector.v1_7_10.codechicken.nei.recipe.Badge;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The texts and lines that GTNH's NEI shows at a slot, and the stacks a slot steps through. */
class SlotExtrasTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @AfterEach
    void emptyList() {
        ItemList.mcc$fill(List.of());
    }

    private static PositionedStack iron() {
        return new PositionedStack(new ItemStack(Items.iron_ingot), 10, 20);
    }

    private static PositionedStack iron(int chance, List<Badge> badges) {
        PositionedStack stack = iron();
        stack.setChance(chance);
        stack.setBadges(badges);
        return stack;
    }

    private static List<String> texts(PositionedStack stack, boolean ingredient) {
        return SlotExtras.badges(stack, ingredient).stream().map(Badge::getText).toList();
    }

    @Test
    void anAlwaysUsedStackSaysNothing() {
        assertEquals(List.of(), texts(iron(), true));
        assertEquals(List.of(), texts(iron(), false));
    }

    @Test
    void chancesAreNamed() {
        PositionedStack half = iron(1250, null);
        assertEquals(1, texts(half, false).size());
        assertEquals(NEIClientUtils.formatChance(0.125F), texts(half, false).get(0));
        assertEquals(texts(half, false), texts(half, true));
        assertEquals(1, SlotExtras.badges(half, false).get(0).getTooltip().size());
    }

    @Test
    void anIngredientOfNoChanceOrNoAmountStays() {
        assertTrue(texts(iron(0, null), true).get(0).contains("ncp") || texts(iron(0, null), true).get(0).equals("NC(P)"));
        PositionedStack mould = new PositionedStack(new ItemStack(Items.iron_ingot, 0), 0, 0);
        String text = texts(mould, true).get(0);
        assertTrue(text.equals("recipe.badge.nc") || text.equals("NC"), text);
        assertEquals(List.of(), texts(mould, false), "a result of no amount is not an ingredient that stays");
    }

    @Test
    void theHandlersOwnBadgesWin() {
        PositionedStack stack = iron(5000, List.of(new Badge("x2", "twice")));
        assertEquals(List.of("x2"), texts(stack, false));
        assertEquals(List.of("x2"), texts(stack.copy(), false), "a copy keeps them");
        assertEquals(List.of(), texts(iron(5000, List.of()), false));
    }

    @Test
    void aStackOfAnyDamageBecomesEverySubtype() {
        ItemStack any = new ItemStack(Blocks.wool, 3, 32767);
        assertEquals(1, new PositionedStack(any, 0, 0).items.length, "no list yet: the plain item");
        Item wool = any.getItem();
        ItemList.mcc$fill(List.of(new ItemStack(wool, 1, 0), new ItemStack(wool, 1, 4), new ItemStack(wool, 1, 14)));
        PositionedStack stack = new PositionedStack(any, 0, 0);
        assertEquals(List.of(0, 4, 14), java.util.Arrays.stream(stack.items).map(ItemStack::getItemDamage).toList());
        for (ItemStack s : stack.items) assertEquals(3, ItemStack.mcc$get$stackSize(s));
        assertEquals(1, new PositionedStack(any, 0, 0, false).items.length, "asked not to");
    }

    @Test
    void aSlotKnowsItsPlaceAndSize() {
        PositionedStack stack = iron();
        assertTrue(stack.contains(9, 19) && stack.contains(26, 36));
        assertTrue(!stack.contains(8, 19) && !stack.contains(27, 36));
        PositionedStack.Tank tank = new PositionedStack.Tank(new ItemStack(Items.water_bucket), 1, 2, 18, 40, 8000);
        PositionedStack copy = tank.copy();
        assertTrue(copy instanceof PositionedStack.Tank t && t.getCapacity() == 8000 && t.height == 40, "a copy of a tank is one");
        assertNotSame(tank.items[0], copy.items[0]);
    }

    @Test
    void amountsAndChancesAreWrittenAsNeiDid() {
        java.util.Locale before = java.util.Locale.getDefault(java.util.Locale.Category.FORMAT);
        java.util.Locale.setDefault(java.util.Locale.Category.FORMAT, java.util.Locale.US);
        try {
            assertEquals("12.5%", NEIClientUtils.formatChance(0.125F));
            assertEquals("100%", NEIClientUtils.formatChance(1));
            assertEquals("144,000 L", NEIClientUtils.formatFluid(144000));
        } finally {
            java.util.Locale.setDefault(java.util.Locale.Category.FORMAT, before);
        }
    }
}
