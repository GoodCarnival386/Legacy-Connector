package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10's startGame made two font renderers, the second on the rune sheet of the enchanting table; mods write hidden words with it. */
class RuneFont1710Test {
    private Minecraft game;

    @BeforeEach
    void game() throws ReflectiveOperationException {
        GameForTests.boot();
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        game = (Minecraft) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(Minecraft.class); // its constructor wants a running client
        game.standardGalacticFontRenderer = FontRenderer.INSTANCE;
    }

    @Test
    void theRunesHaveARendererOfTheirOwnOnTheRuneSheet() throws ReflectiveOperationException {
        FontRenderer runes = game.mcc$makeGalacticFont();
        assertNotSame(FontRenderer.INSTANCE, runes);
        assertSame(runes, game.standardGalacticFontRenderer);
        var sheet = FontRenderer.class.getDeclaredField("locationFontTexture");
        sheet.setAccessible(true);
        assertEquals("minecraft:textures/font/ascii_sga.png", String.valueOf(sheet.get(runes)));
        assertSame(runes, game.mcc$makeGalacticFont());
    }

    @Test
    void aRendererAModHasPutThereStays() {
        FontRenderer own = new FontRenderer() {};
        game.standardGalacticFontRenderer = own;
        assertSame(own, game.mcc$makeGalacticFont());
    }
}
