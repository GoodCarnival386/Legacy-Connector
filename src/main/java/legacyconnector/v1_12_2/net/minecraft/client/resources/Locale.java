package legacyconnector.v1_12_2.net.minecraft.client.resources;

import java.util.Map;

/**
 * The loaded translations of the current language ({@code I18n.i18nLocale}). {@code properties} is the game's own table (mods read it, and
 * add entries to it at run time).
 */
public class Locale {
    // Match the vanilla declaration order for mods which discover the translation table by index.
    private static final com.google.common.base.Splitter SPLITTER = com.google.common.base.Splitter.on('=').limit(2);
    private static final java.util.regex.Pattern PATTERN = java.util.regex.Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");
    /** A live view, including when a legacy mod reads this field with java.lang.reflect.Field.get. */
    @Deprecated
    public Map<String, String> properties = new java.util.AbstractMap<>() {
        @Override public java.util.Set<Entry<String, String>> entrySet() { return mcc$translationTable(Locale.this).entrySet(); }
        @Override public String get(Object key) { return mcc$translationTable(Locale.this).get(key); }
        @Override public String put(String key, String value) { return mcc$translationTable(Locale.this).put(key, value); }
        @Override public String remove(Object key) { return mcc$translationTable(Locale.this).remove(key); }
        @Override public void clear() { mcc$translationTable(Locale.this).clear(); }
    };
    private boolean unicode;
    /** The layer's own state, in a nested holder: mods find the translation table by type (as "the" Map field). */
    private final Fallback mcc$fallback = new Fallback();

    private static final class Fallback {
        final Map<String, String> properties = new java.util.concurrent.ConcurrentHashMap<>();
        /** Whether this is a table a mod made and filled itself, not the game's. */
        boolean own;
    }

    String mcc$fallbackTranslation(String key) { return mcc$fallback.properties.get(key); }

    /** 1.12.2: the translation of a key, or the key itself; mods reach it by reflection. */
    private String translateKeyPrivate(String key) {
        if (mcc$fallback.own) return properties.getOrDefault(key, key);
        String own = mcc$fallbackTranslation(key);
        return own != null ? own : net.minecraft.locale.Language.getInstance().getOrDefault(key);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, String> mcc$translationTable(Locale l) {
        var language = net.minecraft.locale.Language.getInstance();
        for (Class<?> c = language.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                var f = c.getDeclaredField("storage");
                f.setAccessible(true);
                Object map = f.get(language);
                if (map instanceof Map<?, ?> m) {
                    try {
                        ((Map<String, String>) m).putAll(Map.of());
                        return (Map<String, String>) m;
                    } catch (UnsupportedOperationException e) {
                        // an immutable table: writable copy below
                    }
                    var copy = new java.util.HashMap<>((Map<String, String>) m);
                    f.set(language, copy);
                    return copy;
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // try the superclass
            }
        }
        return l.mcc$fallback.properties;
    }

    /**
     * Reads the languages, one over the other. A mod that makes a table for itself gets one with these languages alone (JourneyMap asks for the English
     * words so); the game's keeps what it has, today's words among it, and gets these on top.
     */
    public synchronized void loadLocaleDataFiles(IResourceManager resourceManager, java.util.List<String> languageList) {
        Map<String, String> read = new java.util.HashMap<>();
        for (String language : languageList) {
            String file = String.format("lang/%s.lang", language);
            for (String domain : resourceManager.getResourceDomains()) {
                try {
                    mcc$readGame(domain, language, read);
                    for (IResource resource : resourceManager.getAllResources(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(domain, file))) {
                        try (var in = resource.getInputStream()) {
                            mcc$read(in, read);
                        }
                    }
                } catch (java.io.IOException e) {
                    // no such language in this domain
                }
            }
        }
        if (this == I18n.i18nLocale) {
            properties.putAll(read);
        } else {
            properties = read;
            mcc$fallback.own = true;
        }
        checkUnicode();
    }

    /** Today's files hold their words as JSON; the game's own and those of modern mods have nothing else. */
    private static void mcc$readGame(String domain, String language, Map<String, String> into) {
        var file = net.minecraft.resources.ResourceLocation.tryBuild(org.kylebeep.legacyconnector.v1_12_2.UnitIds1122.own(domain),
                "lang/" + language.toLowerCase(java.util.Locale.ROOT) + ".json");
        var game = net.minecraft.client.Minecraft.getInstance();
        if (file == null || game == null) return;
        for (var resource : game.getResourceManager().getResourceStack(file)) {
            try (var in = resource.open()) {
                net.minecraft.locale.Language.loadFromJson(in, into::put);
            } catch (java.io.IOException | com.google.gson.JsonParseException e) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Resources").warn("Could not read {}: {}", file, e.toString());
            }
        }
    }

    private static void mcc$read(java.io.InputStream in, Map<String, String> into) throws java.io.IOException {
        byte[] all = in.readAllBytes();
        var lines = new String(all, java.nio.charset.StandardCharsets.UTF_8).lines().toList();
        // Forge: a file that says so is read as Java properties
        if (lines.stream().anyMatch(l -> !l.isEmpty() && l.charAt(0) == '#' && l.substring(1).trim().equals("PARSE_ESCAPES"))) {
            var escaped = new java.util.Properties();
            escaped.load(new java.io.StringReader(new String(all, java.nio.charset.StandardCharsets.UTF_8)));
            escaped.forEach((key, value) -> into.put((String) key, PATTERN.matcher((String) value).replaceAll("%$1s")));
            return;
        }
        for (String line : lines) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] parts = com.google.common.collect.Iterables.toArray(SPLITTER.split(line), String.class);
            if (parts.length == 2) into.put(parts[0], PATTERN.matcher(parts[1]).replaceAll("%$1s"));
        }
    }

    public boolean isUnicode() {
        return unicode;
    }

    private void checkUnicode() {
        int wide = 0;
        int all = 0;
        for (String text : properties.values()) {
            all += text.length();
            for (int i = 0; i < text.length(); i++) if (text.charAt(i) >= 256) wide++;
        }
        unicode = (float) wide / (float) all > 0.1D;
    }

    public String formatMessage(String key, Object[] format) {
        if (!mcc$fallback.own) return I18n.format(key, format);
        String text = translateKeyPrivate(key);
        try {
            return String.format(text, format);
        } catch (java.util.IllegalFormatException e) {
            return "Format error: " + text;
        }
    }

    public boolean hasKey(String key) {
        return mcc$fallback.own ? properties.containsKey(key) : I18n.hasKey(key);
    }
}
