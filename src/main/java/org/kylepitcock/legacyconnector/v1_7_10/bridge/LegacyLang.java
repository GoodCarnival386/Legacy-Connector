package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import net.minecraft.locale.Language;
import org.kylepitcock.legacyconnector.core.pack.GeneratedTranslations;

/**
 * Legacy translation keys the modern language does not hold, resolved as 1.7.10 resolved them (asked by the client language on a
 * miss, see {@code ClientLanguageLegacyKeysMixin}): keys mods register from code at any time (LanguageRegistry, StringTranslate),
 * also after the generated resource pack was built; the en_US lang files of the legacy jars; and 1.7.10 vanilla keys
 * ({@code tile.stone.name}) through their modern counterparts. So a {@code Component.translatable} of a legacy key (item and block
 * names, Jade's tooltip) shows what 1.7.10 showed.
 */
public final class LegacyLang {
    private LegacyLang() {
    }

    /**
     * Modern description ids of legacy content whose text is under other keys: a 1.12 block whose own key no lang file has, named by its
     * item's key as 1.12's item stack named it (an ItemBlock that puts the mod's namespace into the key), an entity type named
     * by the key its legacy registration name gave in 1.12. Each maps to the legacy keys to try, in order.
     */
    private static final java.util.Map<String, java.util.function.Supplier<java.util.List<String>>> ALIASES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> IN_ALIAS = new ThreadLocal<>();

    /** Lets a missing {@code key} show the text of the first of {@code candidates} the language has (the first registration of a key wins). */
    public static void alias(String key, java.util.function.Supplier<java.util.List<String>> candidates) {
        if (key != null && candidates != null) ALIASES.putIfAbsent(key, candidates);
    }

    private static String aliased(Language lang, String key) {
        var candidates = ALIASES.get(key);
        if (candidates == null || IN_ALIAS.get() != null) return null;
        IN_ALIAS.set(Boolean.TRUE);
        try {
            java.util.List<String> keys = candidates.get();
            if (keys == null) return null;
            for (String candidate : keys) {
                if (candidate != null && !candidate.equals(key) && lang.has(candidate)) return lang.getOrDefault(candidate, candidate);
            }
            return null;
        } catch (RuntimeException | LinkageError e) {
            return null;
        } finally {
            IN_ALIAS.remove();
        }
    }

    /** The text of {@code key}, or null when no legacy source has it. O(1): a few map lookups. */
    public static String lookup(Language lang, String key) {
        if (key == null) return null;
        String registered = GeneratedTranslations.get("en_US", key);
        if (registered != null) return registered;
        String alias = aliased(lang, key);
        if (alias != null) return alias;
        String tag = OreDictBridge.tagTranslation(key);
        if (tag != null) return tag;
        // the accessory slot tags the Baubles bridge fills (curios:ring, ...): named as the accessory mod names the slot
        if (key.startsWith("tag.item.curios.") && key.indexOf('.', "tag.item.curios.".length()) < 0) {
            String slot = "curios.identifier." + key.substring("tag.item.curios.".length());
            if (lang.has(slot)) return lang.getOrDefault(slot, key);
        }
        String generic = VanillaNames.genericName(key);
        if (generic != null) return generic;
        String modern = legacyconnector.v1_7_10.net.minecraft.util.StatCollector.mcc$modernKey(key);
        if (modern == null || modern.equals(key) || !lang.has(modern)) return org.kylepitcock.legacyconnector.core.VanillaLangKeys.text(lang, key);
        return lang.getOrDefault(modern, key);
    }
}
