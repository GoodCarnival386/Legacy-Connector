package org.kylebeep.legacyconnector.v1_7_10.bridge;

import net.minecraft.locale.Language;
import org.kylebeep.legacyconnector.core.pack.GeneratedTranslations;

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

    /** Text shown for a key when neither the languages nor its aliases have any (a technical block the mod never named). */
    private static final java.util.Map<String, String> FALLBACK_TEXT = new java.util.concurrent.ConcurrentHashMap<>();

    /** Lets a {@code key} that nothing translates show {@code text} rather than the raw key. */
    public static void fallbackText(String key, String text) {
        if (key != null && text != null && !text.isEmpty()) FALLBACK_TEXT.putIfAbsent(key, text);
    }

    /** Names put together when asked ("Hedge Spider Spawn Egg" from the mob's own name). */
    private static final java.util.Map<String, java.util.function.Supplier<String>> COMPUTED = new java.util.concurrent.ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> IN_COMPUTED = new ThreadLocal<>();

    /**
     * Lets a {@code key} no language has show what {@code text} answers. For content whose name its object works out (an item's
     * {@code getName}): lists that go by the description key alone (item viewers, inspectors) show the same name.
     */
    public static void computed(String key, java.util.function.Supplier<String> text) {
        if (key != null && text != null) COMPUTED.putIfAbsent(key, text);
    }

    private static String computed(String key) {
        var text = COMPUTED.get(key);
        if (text == null || IN_COMPUTED.get() != null) return null;
        IN_COMPUTED.set(Boolean.TRUE);
        try {
            String s = text.get();
            return s == null || s.isEmpty() ? null : s;
        } catch (RuntimeException | LinkageError e) {
            return null;
        } finally {
            IN_COMPUTED.remove();
        }
    }

    /**
     * The name of a mod's biome under its modern key {@code biome.<namespace>.<path>}. Old versions had no translated biome names, but mods with a
     * map or a title of their own put them into their lang files under their own key ({@code lotr.biome.forodwaithMountains.name}); that text wins in
     * every language it exists in. Otherwise the name the biome gave itself, written as words when it is an identifier ({@code forodwaithMountains}).
     */
    public static void biomeName(String namespace, String path, String name) {
        if (name == null || name.isBlank()) return;
        String key = "biome." + namespace + "." + path;
        java.util.List<String> own = biomeKeys(namespace, name);
        for (String candidate : own) {
            if (GeneratedTranslations.get("en_US", candidate) != null) {
                alias(key, () -> own);
                return;
            }
        }
        GeneratedTranslations.put("en_us", key, biomeWords(name));
    }

    static java.util.List<String> biomeKeys(String namespace, String name) {
        return java.util.List.of(namespace + ".biome." + name + ".name", namespace + ".biome." + name, "biome." + namespace + "." + name + ".name",
                "biome." + namespace + "." + name, "biome." + name + ".name", "biome." + name);
    }

    /** A name with a space or a capital at its start was written to be read; anything else is an identifier. */
    static String biomeWords(String name) {
        if (name.indexOf(' ') >= 0 || !Character.isLowerCase(name.charAt(0))) return name;
        String words = readable(name);
        return words == null ? name : words;
    }

    /** "fakeAir", "tile.gaia_head" to "Fake Air", "Gaia Head": a readable name from an identifier. */
    public static String readable(String id) {
        if (id == null) return null;
        String s = id.substring(id.lastIndexOf('.') + 1);
        s = s.substring(s.indexOf(':') + 1).replaceAll("([a-z0-9])([A-Z])", "$1 $2").replace('_', ' ').trim();
        StringBuilder b = new StringBuilder(s.length());
        for (String w : s.split("\\s+")) {
            if (w.isEmpty()) continue;
            if (b.length() > 0) b.append(' ');
            b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return b.length() == 0 ? null : b.toString();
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
        String computed = computed(key);
        if (computed != null) return computed;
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
        if (modern != null && !modern.equals(key) && lang.has(modern)) return lang.getOrDefault(modern, key);
        String vanilla = org.kylebeep.legacyconnector.core.VanillaLangKeys.text(lang, key);
        if (vanilla != null) return vanilla;
        String code = org.kylebeep.legacyconnector.core.CodeNames.text(key);
        return code != null ? code : FALLBACK_TEXT.get(key);
    }
}
