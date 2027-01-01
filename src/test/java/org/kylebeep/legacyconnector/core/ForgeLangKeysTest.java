package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import legacyconnector.v1_20_1.net.minecraftforge.common.ForgeI18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyLang;

/** Forge's own texts under the keys they had up to 1.20.1. */
class ForgeLangKeysTest {
    private static Language language(Map<String, String> texts) {
        return new Language() {
            @Override public String getOrDefault(String key, String fallback) { return texts.getOrDefault(key, fallback); }
            @Override public boolean has(String key) { return texts.containsKey(key); }
            @Override public boolean isDefaultRightToLeft() { return false; }
            @Override public FormattedCharSequence getVisualOrder(FormattedText text) { return sink -> true; }
        };
    }

    @Test
    void theOldKeyReadsTheLanguageOfThePlayer() {
        Map<String, String> german = new HashMap<>();
        german.put("neoforge.container.enchant.limitedEnchantability", "Begrenzt");
        german.put("neoforge.swim_speed", "Tempo");
        assertEquals("Begrenzt", LegacyLang.lookup(language(german), "forge.container.enchant.limitedEnchantability"));
        assertEquals("Tempo", LegacyLang.lookup(language(german), "attribute.name.forge.swim_speed"));
        assertNull(ForgeLangKeys.text("commands.forge.arguments.enum.invalid", german::containsKey, german::get), "no text of today, no answer");
        assertNull(ForgeLangKeys.text("forge.configgui.zombieBabyChance", k -> true, k -> k), "a key that is gone is left alone");
        assertEquals("%s mods loaded", LegacyLang.lookup(language(german), "fml.menu.loadingmods"));
    }

    /** Forge's helper fills the placeholders of Java's message format ({0}), as the texts of mods for it have them, and the layer's own %s. */
    @Test
    void forgesHelperFillsItsPlaceholders() {
        assertEquals("Server: A\nClient: B", ForgeI18n.parseFormat("Server: {0}\nClient: {1}", "A", "B"));
        assertEquals("2 mods present", ForgeI18n.parseFormat("{0,choice,1#1 mod|1<%1$s mods} present", 2));
        assertEquals("5 mods loaded", ForgeI18n.parseFormat("%s mods loaded", 5));
        assertEquals("as {x} is", ForgeI18n.parseFormat("as {x} is", 1), "a text without placeholders stays");
    }

    @Test
    void theLoaderHasEveryText() throws IOException {
        var file = ForgeLangKeysTest.class.getResourceAsStream("/assets/neoforge/lang/en_us.json");
        assertNotNull(file);
        try (var in = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            JsonObject texts = JsonParser.parseReader(in).getAsJsonObject();
            TreeSet<String> missing = new TreeSet<>();
            TreeSet<String> stillThere = new TreeSet<>();
            ForgeLangKeys.keys().forEach((old, now) -> {
                if (!now.startsWith("=") && !texts.has(now)) missing.add(now);
                if (texts.has(old)) stillThere.add(old);
            });
            assertEquals(new TreeSet<String>(), missing);
            assertEquals(new TreeSet<String>(), stillThere);
            assertEquals(true, ForgeLangKeys.keys().size() > 60);
        }
    }
}
