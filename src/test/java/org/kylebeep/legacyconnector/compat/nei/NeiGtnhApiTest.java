package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import legacyconnector.v1_7_10.codechicken.nei.ItemList;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils;
import legacyconnector.v1_7_10.codechicken.nei.NEIServerUtils;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;
import legacyconnector.v1_7_10.codechicken.nei.api.ItemFilter;
import legacyconnector.v1_7_10.codechicken.nei.recipe.GuiRecipeTab;
import legacyconnector.v1_7_10.codechicken.nei.recipe.HandlerInfo;
import legacyconnector.v1_7_10.codechicken.nei.recipe.RecipeCatalysts;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyText;

/** What later NEI builds added and mods use: item filters, which ingredients are at hand, messages, the tooltip's lines. */
class NeiGtnhApiTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The later NEI renamed the keys for recipes and uses and answers to both names; a mod's own binding under either is the one it gets. */
    @Test
    void theKeysForRecipesAndUsesHaveTwoNames() {
        assertEquals(19, legacyconnector.v1_7_10.codechicken.nei.NEIClientConfig.getKeyBinding("gui.recipe"));
        assertEquals(19, legacyconnector.v1_7_10.codechicken.nei.NEIClientConfig.getKeyBinding("recipe.recipe"));
        assertEquals(22, legacyconnector.v1_7_10.codechicken.nei.NEIClientConfig.getKeyBinding("recipe.usage"));
        assertEquals(48, legacyconnector.v1_7_10.codechicken.nei.NEIClientConfig.getKeyBinding("gui.hide_bookmarks"));
        assertEquals(0, legacyconnector.v1_7_10.codechicken.nei.NEIClientConfig.getKeyBinding("no.such.key"));
        assertEquals(0, legacyconnector.v1_7_10.codechicken.nei.NEIClientConfig.getKeyBinding(null));
    }

    @Test
    void aTabsItemAndTheMachinesAreKept() {
        ItemStack coal = new ItemStack(Items.coal), stick = new ItemStack(Items.stick);
        var info = new HandlerInfo.Builder("some.Handler", "Some Mod", "some").setDisplayStack(coal).setHeight(82).build();
        assertEquals(82, info.getHeight());
        assertEquals(166, info.getWidth());
        GuiRecipeTab.handlerMap.put("some.Handler", info);
        assertSame(info, GuiRecipeTab.getHandlerInfo("some.Handler", null));
        assertSame(coal, NeiMessages.icon(List.of("other", "some.Handler")));
        assertNull(NeiMessages.icon(List.of("other")));

        assertEquals(Integer.MAX_VALUE, info.getMaxRecipesPerPage());
        info.setHandlerDimensions(90, 170, 1);
        assertEquals(90, info.getHeight());
        assertEquals(170, info.getWidth());
        assertEquals(1, info.getMaxRecipesPerPage());
        info.setHandlerDimensions(180, 100);
        assertEquals(100, info.getHeight());
        assertEquals(180, info.getWidth());

        assertTrue(RecipeCatalysts.getRecipeCatalysts("some.Handler").isEmpty());
        RecipeCatalysts.putRecipeCatalysts("some.Handler", java.util.Arrays.asList(coal, null, stick));
        assertEquals(2, RecipeCatalysts.getRecipeCatalysts("some.Handler").size());
        RecipeCatalysts.loadCatalystInfo();
        assertTrue(RecipeCatalysts.containsCatalyst("some.Handler", stick));
        RecipeCatalysts.removeRecipeCatalyst("some.Handler", stick);
        assertFalse(RecipeCatalysts.containsCatalyst("some.Handler", stick));
        assertTrue(RecipeCatalysts.containsCatalyst("some.Handler", coal));
    }

    @Test
    void theFiltersCombine() {
        ItemStack coal = new ItemStack(Items.coal), stick = new ItemStack(Items.stick);
        ItemFilter isCoal = s -> s.getItem() == Items.coal;
        ItemFilter broken = s -> {
            throw new IllegalStateException("on purpose");
        };
        assertTrue(new ItemList.EverythingItemFilter().matches(coal));
        assertFalse(new ItemList.NothingItemFilter().matches(coal));
        assertFalse(new ItemList.NegatedItemFilter(isCoal).matches(coal));
        assertTrue(new ItemList.NegatedItemFilter(null).matches(coal));
        assertTrue(new ItemList.PatternItemFilter(Pattern.compile(".")).matches(stick));
        assertFalse(new ItemList.PatternItemFilter(Pattern.compile("no such name")).matches(stick));

        ItemList.AnyMultiItemFilter any = new ItemList.AnyMultiItemFilter();
        assertFalse(any.matches(coal), "no filter takes it");
        any.filters.add(broken);
        any.filters.add(isCoal);
        assertTrue(any.matches(coal));
        assertFalse(any.matches(stick));

        assertTrue(new ItemList.AllMultiItemFilter().matches(coal), "no filter refuses it");
        assertTrue(new ItemList.AllMultiItemFilter(broken, isCoal).matches(coal));
        assertFalse(new ItemList.AllMultiItemFilter(isCoal, new ItemList.NothingItemFilter()).matches(coal));
    }

    @Test
    void oneItemServesOneIngredient() {
        List<PositionedStack> recipe = List.of(at(0, Items.coal), at(18, Items.coal), at(36, Items.stick));
        List<ItemStack> held = new ArrayList<>(List.of(new ItemStack(Items.coal, 1), new ItemStack(Items.stick, 4)));
        var states = NEIClientUtils.presenceOverlay(recipe, held);
        assertEquals(List.of(true, false, true), states.stream().map(s -> s.isPresent()).toList());
        assertSame(recipe.get(1), states.get(1).getSlot());
    }

    private static PositionedStack at(int x, legacyconnector.v1_7_10.net.minecraft.item.Item item) {
        return new PositionedStack(new ItemStack(item), x, 0, false);
    }

    @Test
    void itemsAreNamedByModNameAndDamage() {
        assertSame(Items.coal, NEIServerUtils.getModdedItem("minecraft:coal", null).getItem());
        assertEquals(1, NEIServerUtils.getModdedItem("minecraft:coal:1", null).getItemDamage());
        assertNull(NEIServerUtils.getModdedItem("coal", null));
        assertNull(NEIServerUtils.getModdedItem("minecraft:no_such_item", null));
    }

    @Test
    void aMessageNamesTheTabsItem() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("handler", "a.mod.PressHandler");
        tag.setString("itemName", "minecraft:stick");
        assertTrue(NeiMessages.take("registerHandlerInfo", tag));
        assertSame(Items.stick, NeiMessages.icon(List.of("press", "a.mod.PressHandler")).getItem());
        assertNull(NeiMessages.icon(List.of("other")));
        assertFalse(NeiMessages.take("addItemInfo", tag));
        assertFalse(NeiMessages.take("registerCatalystInfo", new NBTTagCompound()));
    }

    @Test
    void aDrawnLineKeepsItsColours() {
        assertEquals("plain", LegacyText.formatted(Component.literal("plain").getVisualOrderText()));
        assertEquals("\u00a7bname", LegacyText.formatted(Component.literal("name").withStyle(ChatFormatting.AQUA).getVisualOrderText()));
        assertEquals("\u00a7a+3\u00a7r damage", LegacyText.formatted(Component.literal("\u00a7a+3\u00a7r damage").getVisualOrderText()));
        assertEquals("a\u00a7lb\u00a7rc", LegacyText.formatted(
                Component.literal("a").append(Component.literal("b").withStyle(ChatFormatting.BOLD)).append("c").getVisualOrderText()));
    }
}
