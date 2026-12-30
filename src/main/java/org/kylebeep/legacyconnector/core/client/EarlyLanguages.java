package org.kylebeep.legacyconnector.core.client;

import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.metadata.language.LanguageMetadataSection;

/**
 * The game's languages while the mods load. The old games had made their language manager by then, and had read the packs' languages into it before the mods'
 * preInit; the modern one is made after the mods. Until it is there the languages come from the game's own pack, where it takes them from too.
 */
public final class EarlyLanguages {
    private EarlyLanguages() {}

    private static volatile Map<String, LanguageInfo> own;

    /** The languages by code; empty when there is no game. */
    public static Map<String, LanguageInfo> all() {
        Minecraft game = Minecraft.getInstance();
        if (game == null) return Map.of();
        var manager = game.getLanguageManager();
        if (manager != null) return manager.getLanguages();
        Map<String, LanguageInfo> known = own;
        if (known != null) return known;
        var pack = game.getVanillaPackResources();
        if (pack == null) return Map.of();
        try {
            LanguageMetadataSection section = pack.getMetadataSection(LanguageMetadataSection.TYPE);
            return own = section == null ? Map.of() : section.languages();
        } catch (RuntimeException e) {
            return own = Map.of();
        }
    }

    /** Selects a language: before the game's manager is there, by the option the manager is made with. */
    public static void select(String code) {
        Minecraft game = Minecraft.getInstance();
        if (game == null || code == null) return;
        var manager = game.getLanguageManager();
        if (manager != null) manager.setSelected(code);
        else if (game.options != null) game.options.languageCode = code;
    }
}
