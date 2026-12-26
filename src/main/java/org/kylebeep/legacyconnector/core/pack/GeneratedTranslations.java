package org.kylebeep.legacyconnector.core.pack;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Translations registered from code (LanguageRegistry.addName and friends), served as generated lang files. */
public final class GeneratedTranslations {
    private static final Map<String, Map<String, String>> BY_LANG = new ConcurrentHashMap<>();
    /**
     * The lang files bundled in legacy jars, read when the mods are constructed (FML 1.7.10 injected every jar's
     * {@code assets/<domain>/lang/en_US.lang} into the server translation table before construction, so names translated
     * in static initializers worked). Consulted by {@link #get} but not exported: the jars' converted lang files serve the client.
     */
    private static final Map<String, Map<String, String>> BUNDLED = new ConcurrentHashMap<>();

    private GeneratedTranslations() {}

    private static String lang(String legacy) {
        return legacy.toLowerCase(Locale.ROOT);
    }

    public static void put(String lang, String key, String value) {
        BY_LANG.computeIfAbsent(lang(lang), k -> new ConcurrentHashMap<>()).put(key, value);
    }

    /** The live table of one language (writes are served like {@link #put}). */
    public static Map<String, String> table(String lang) {
        return BY_LANG.computeIfAbsent(lang(lang), k -> new ConcurrentHashMap<>());
    }

    public static String get(String lang, String key) {
        if (key == null) return null;
        Map<String, String> m = BY_LANG.get(lang(lang));
        String v = m == null ? null : m.get(key);
        if (v != null) return v;
        Map<String, String> b = BUNDLED.get(lang(lang));
        return b == null ? null : b.get(key);
    }

    /** How many translations {@link #get} knows in a language: tells whether more were registered since the last look. */
    public static int size(String lang) {
        Map<String, String> m = BY_LANG.get(lang(lang)), b = BUNDLED.get(lang(lang));
        return (m == null ? 0 : m.size()) + (b == null ? 0 : b.size());
    }

    /** A translation from a legacy jar's own lang file (see {@link #BUNDLED}). */
    public static void putBundled(String lang, String key, String value) {
        BUNDLED.computeIfAbsent(lang(lang), k -> new ConcurrentHashMap<>()).put(key, value);
    }

    private static final java.util.regex.Pattern EN_US = java.util.regex.Pattern.compile("assets/[^/]+/lang/en_us\\.(lang|json)",
            java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final Map<java.nio.file.Path, java.lang.ref.SoftReference<Map<String, String>>> ENGLISH = new ConcurrentHashMap<>();

    /** The English texts in one mod's jar or folder, whatever another mod, the player's language or the mod's code say; none when it cannot be read. */
    public static Map<String, String> english(java.nio.file.Path mod) {
        var known = ENGLISH.get(mod);
        Map<String, String> texts = known == null ? null : known.get();
        if (texts == null) {
            Map<String, String> read = new java.util.HashMap<>();
            readEnglish(mod, read::put);
            ENGLISH.put(mod, new java.lang.ref.SoftReference<>(texts = Map.copyOf(read)));
        }
        return texts;
    }

    /** Reads every {@code assets/<domain>/lang/en_US.lang} of a jar or mod folder, or the {@code en_us.json} of a translated one. */
    public static void readEnglish(java.nio.file.Path mod, java.util.function.BiConsumer<String, String> out) {
        if (java.nio.file.Files.isDirectory(mod)) {
            java.util.List<java.nio.file.Path> files;
            try (var walk = java.nio.file.Files.walk(mod, 4)) {
                files = walk.filter(f -> EN_US.matcher(mod.relativize(f).toString().replace('\\', '/')).matches() && java.nio.file.Files.isRegularFile(f)).sorted().toList();
            } catch (java.io.IOException | RuntimeException e) {
                return;
            }
            for (var file : files) {
                try (var in = java.nio.file.Files.newInputStream(file)) {
                    readEnglish(file.toString(), in, out);
                } catch (java.io.IOException | RuntimeException ignored) {
                    // a broken lang file adds nothing, as in FML
                }
            }
            return;
        }
        if (!java.nio.file.Files.isRegularFile(mod)) return;
        try (var zip = new java.util.zip.ZipFile(mod.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var e = entries.nextElement();
                if (e.isDirectory() || !EN_US.matcher(e.getName()).matches()) continue;
                try (var in = zip.getInputStream(e)) {
                    readEnglish(e.getName(), in, out);
                } catch (java.io.IOException | RuntimeException ignored) {
                    // a broken lang file adds nothing, as in FML
                }
            }
        } catch (java.io.IOException | RuntimeException ignored) {
            // unreadable jar: FML logged and continued
        }
    }

    private static void readEnglish(String name, java.io.InputStream in, java.util.function.BiConsumer<String, String> out) {
        if (name.endsWith(".json")) net.minecraft.locale.Language.loadFromJson(in, out);
        else legacyconnector.v1_7_10.net.minecraft.util.StringTranslate.parseLangFile(in).forEach((k, v) -> out.accept(k, v.trim()));
    }

    static void contribute(Map<String, Supplier<byte[]>> out) {
        for (var e : BY_LANG.entrySet()) {
            JsonObject json = new JsonObject();
            new TreeMap<>(e.getValue()).forEach(json::addProperty);
            byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
            out.put("assets/legacyconnector/lang/" + e.getKey() + ".json", () -> bytes);
        }
    }
}
