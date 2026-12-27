package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringDecomposer;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.LegacyText;

/** Which letters of an old mod's item name the game tilts: its own code puts the tilt around the name of every renamed item. */
class StraightNamesTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    /** The letters as the game draws a renamed item's name: tilted ones in upper case, straight ones in lower case. */
    private static String drawn(Component name) {
        Component shown = Component.empty().append(name).withStyle(ChatFormatting.AQUA).withStyle(ChatFormatting.ITALIC);
        StringBuilder out = new StringBuilder();
        StringDecomposer.iterateFormatted(shown, Style.EMPTY, (at, style, c) -> {
            String letter = new String(Character.toChars(c));
            out.append(style.isItalic() ? letter.toUpperCase() : letter.toLowerCase());
            return true;
        });
        return out.toString();
    }

    private static legacyconnector.v1_7_10.net.minecraft.item.ItemStack old(ItemStack stack) {
        return legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(stack);
    }

    private static String named1122(String name) {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        var old = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.view(stack);
        old.setStackDisplayName(name);
        assertEquals(name, old.getDisplayName());
        Component given = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(old).get(DataComponents.CUSTOM_NAME);
        assertNotNull(given);
        assertEquals(name, LegacyText.of(given));
        return drawn(given);
    }

    @Test
    void aNameOnlyForTheHudIsStraight() {
        ItemStack held = new ItemStack(Items.IRON_SWORD);
        Component before = HeldNames1710.before(held);
        old(held).setStackDisplayName("Hardy Sword");
        assertEquals("HARDY SWORD", drawn(held.getHoverName()));
        HeldNames1710.after(held, before);
        assertEquals("hardy sword", drawn(held.getHoverName()));
        assertEquals("Hardy Sword", old(held).getDisplayName());
    }

    @Test
    void aNameThePlayerGaveKeepsItsTilt() {
        ItemStack held = new ItemStack(Items.IRON_SWORD);
        held.set(DataComponents.CUSTOM_NAME, Component.literal("Sting"));
        Component before = HeldNames1710.before(held);
        HeldNames1710.after(held, before);
        assertEquals("STING", drawn(held.getHoverName()));
    }

    @Test
    void aResetInTheNameEndsTheTilt() {
        for (String name : new String[] {"\u00a7rPick", "Big \u00a7rPick", "\u00a76Pick", "\u00a7r\u00a7oPick", "\u00a7lPick", "Pick"}) {
            String straight = switch (name) {
                case "\u00a7rPick", "\u00a76Pick" -> "pick";
                case "Big \u00a7rPick" -> "BIG pick";
                default -> "PICK";
            };
            ItemStack stack = new ItemStack(Items.IRON_SWORD);
            old(stack).setStackDisplayName(name);
            assertEquals(straight, drawn(stack.getHoverName()), name);
            assertEquals(name, old(stack).getDisplayName());
            assertEquals(straight, named1122(name), "1.12.2 " + name);
        }
    }

    @Test
    void readingANameAgainDoesNotChangeIt() {
        String name = "Big \u00a7rPick";
        for (int i = 0; i < 3; i++) assertEquals("Big \u00a7rPick", name = LegacyText.of(LegacyText.text(name)));
    }
}
