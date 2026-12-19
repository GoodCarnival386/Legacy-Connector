package org.kylepitcock.legacyconnector.compat.kubejs;

import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.kylepitcock.legacyconnector.compat.kubejs.zen.ZenTranslator;

/**
 * Runs translated ZenScript in KubeJS's Rhino against the real {@link LegacyZen} runtime, with a fake game ({@link FakeHost}) and the
 * changes as the recipe sink. No Minecraft bootstrap: item, ore and mod lookups are the fake's.
 */
final class ZenHarness {
    private ZenHarness() {}

    /** Annotations named like ZenScript's ({@link ZenAddons} matches them by simple name). */
    @Retention(RetentionPolicy.RUNTIME)
    @interface ZenClass {
        String value();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @interface ZenMethod {
        String value() default "";
    }

    @Retention(RetentionPolicy.RUNTIME)
    @interface ZenGetter {
        String value() default "";
    }

    /**
     * A game where every item name exists (its id is the lower-cased name, {@code _<meta>} for metadata), except names in the
     * {@code missing} namespace; ores hold what {@link #ores} says; mods in {@link #mods} are loaded ({@link #allMods}: every mod, and
     * every other ore holds one item).
     */
    static final class FakeHost implements ZenHost {
        final Map<String, List<ItemRef>> ores = new HashMap<>();
        final Set<String> mods = new HashSet<>(Set.of("minecraft"));
        boolean allMods;
        final List<String> log = new ArrayList<>();

        @Override
        public String modernItemId(String version, String name, int meta) {
            String full = (name.indexOf(':') < 0 ? "minecraft:" + name : name).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9:/._-]", "_");
            if (full.startsWith("missing:")) return null;
            int colon = full.indexOf(':');
            String ns = full.substring(0, colon), path = full.substring(colon + 1).replace(':', '_');
            return ns + ":" + path + (meta > 0 ? "_" + meta : "");
        }

        @Override
        public String oreTag(String ore) {
            return "c:" + ore.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
        }

        @Override
        public List<ItemRef> oreItems(String version, String ore) {
            if (allMods && !ores.containsKey(ore)) return List.of(new ItemRef("fake:" + oreTag(ore).substring(2), 0));
            return ores.getOrDefault(ore, List.of());
        }

        @Override
        public Object itemProperty(String version, String name, int meta, String property) {
            return switch (property) {
                case "displayName" -> "Display " + name;
                case "maxStackSize" -> 64;
                default -> null;
            };
        }

        @Override
        public List<ItemRef> itemsByRegex(String regex) {
            return List.of(new ItemRef("minecraft:stick", 0));
        }

        @Override
        public boolean modLoaded(String id) {
            return allMods || mods.contains(id.toLowerCase(Locale.ROOT));
        }

        @Override
        public List<String> loadedMods() {
            return new ArrayList<>(mods);
        }

        @Override
        public boolean liquidExists(String name) {
            return true;
        }

        @Override
        public void log(String level, String message) {
            log.add(level + ": " + message);
        }

        /** The info lines scripts printed, without the file prefix. */
        List<String> printed() {
            List<String> out = new ArrayList<>();
            for (String l : log) {
                if (!l.startsWith("info: [")) continue;
                out.add(l.substring(l.indexOf("] ") + 2));
            }
            return out;
        }
    }

    /** A translated and loaded script set. */
    record Loaded(LegacyZen zen, Context cx, Map<String, ZenTranslator.Result> translations) {
        ZenChanges run() {
            return zen.runAll(cx);
        }
    }

    /** Translates each file ({@code "1.12.2/dir/x.zs"} to its source) and loads it as KubeJS would, with {@code LegacyZen} bound. */
    static Loaded load(FakeHost host, Map<String, String> files) {
        LegacyZen zen = new LegacyZen(host);
        Context cx = new ContextFactory().enter();
        Scriptable scope = cx.initStandardObjects();
        ScriptableObject.putProperty(scope, "LegacyZen", cx.javaToJS(zen, scope), cx);
        Map<String, ZenTranslator.Result> translations = new LinkedHashMap<>();
        for (var e : files.entrySet()) {
            String key = e.getKey();
            int slash = key.indexOf('/');
            String version = key.substring(0, slash), rel = key.substring(slash + 1);
            ZenTranslator.Result r = ZenTranslator.translate(e.getValue(), version, rel);
            translations.put(key, r);
            cx.evaluateString(scope, r.js(), key.replace(".zs", ".js"), 1, null);
        }
        return new Loaded(zen, cx, translations);
    }

    static ZenChanges run(FakeHost host, Map<String, String> files) {
        return load(host, files).run();
    }

    static ZenChanges run(FakeHost host, String version, String source) {
        return run(host, Map.of(version + "/test.zs", source));
    }
}
