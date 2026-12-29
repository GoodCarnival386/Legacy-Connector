package legacyconnector.v1_7_10.codechicken.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.util.ReadableNumberConverter;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Amounts as the later NEI counts and writes them. */
class ItemAmounts1710Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void amountsOfAnItemAddUp() {
        ItemStackAmount amounts = ItemStackAmount.of(List.of(new ItemStack(Items.iron_ingot, 3), new ItemStack(Items.gold_ingot, 1), new ItemStack(Items.iron_ingot, 64)));
        assertEquals(2, amounts.size());
        assertEquals(67L, amounts.get(new ItemStack(Items.iron_ingot)));
        assertEquals(5L, amounts.getOrDefault(new ItemStack(Items.diamond), 5));
        assertEquals(List.of(67, 1), amounts.values().stream().map(s -> ItemStack.mcc$get$stackSize(s)).toList());
    }

    @Test
    void aCopyStandsAlone() {
        ItemStackAmount first = ItemStackAmount.of(List.of(new ItemStack(Items.iron_ingot, 3)));
        ItemStackAmount copy = ItemStackAmount.of(first);
        assertEquals(first, copy);
        copy.putAll(first);
        assertEquals(6L, copy.get(new ItemStack(Items.iron_ingot)));
        assertEquals(3L, first.get(new ItemStack(Items.iron_ingot)));
        assertEquals(6L, copy.remove(new ItemStack(Items.iron_ingot)));
        assertTrue(copy.isEmpty());
        assertFalse(copy.contains(new ItemStack(Items.iron_ingot)));
        assertNull(copy.get(null));
    }

    @Test
    void largeAmountsAreShort() {
        ReadableNumberConverter numbers = ReadableNumberConverter.INSTANCE;
        assertEquals("9999", numbers.toWideReadableForm(9999));
        assertEquals("12k", numbers.toWideReadableForm(12345));
        assertEquals("999k", numbers.toWideReadableForm(999999));
        assertEquals("1.2M", numbers.toWideReadableForm(1234567));
        assertEquals("1k", numbers.toSlimReadableForm(1500));
        assertEquals("12k", NEIClientUtils.formatSlotAmount(12345, false));
        assertEquals("144L", NEIClientUtils.formatSlotAmount(144, true));
    }

    @Test
    void aFluidsUnitStandsApart() {
        assertTrue(NEIClientUtils.formatFluid(1000).endsWith(" L"));
        assertEquals("144 L", NEIClientUtils.formatFluid(144));
    }
}
