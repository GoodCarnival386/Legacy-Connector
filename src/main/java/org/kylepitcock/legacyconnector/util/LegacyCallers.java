package org.kylepitcock.legacyconnector.util;

import java.net.URI;
import java.util.Optional;

/**
 * Tells whether code on the current stack comes from a jar the loader translated (a legacy mod), so that a compatibility shim can change behaviour for
 * legacy mods only and leave the pack's native mods on NeoForge's own rules. Callers should only ask on their rare path (a stack walk is not free).
 */
public final class LegacyCallers {
    private LegacyCallers() {}

    /** True when any frame of the current stack belongs to a translated legacy jar. */
    public static boolean calledFromTranslatedJar() {
        return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                .walk(s -> s.map(StackWalker.StackFrame::getDeclaringClass).anyMatch(LegacyCallers::fromTranslatedJar));
    }

    /** True when the class is loaded from a translated jar of the loader's cache (not the layer's own jar). */
    public static boolean fromTranslatedJar(Class<?> c) {
        try {
            Module m = c.getModule();
            if (!m.isNamed() || m.getLayer() == null) return false;
            Optional<URI> loc = m.getLayer().configuration().findModule(m.getName()).flatMap(r -> r.reference().location());
            if (loc.isEmpty()) return false;
            // FML's union file system: union:/<path>/.legacyconnector/cache/<translated jar>.jar%23<n>!/
            String u = loc.get().toString();
            int k = u.indexOf("/.legacyconnector/cache/");
            if (k < 0) return false;
            String name = u.substring(k + "/.legacyconnector/cache/".length());
            return name.contains(".jar") && !name.startsWith("legacyconnector-");
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static final java.util.Map<Module, String> SOURCE_VERSIONS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The Minecraft version a translated jar was written for when it is hosted as another ({@code sourceVersion} of its provenance file, e.g. "1.16.5"
     * for a jar run through the 1.20.1 chain), else the empty string. Read once per module.
     */
    public static String sourceVersion(Class<?> c) {
        if (c == null || !c.getModule().isNamed()) return "";
        return SOURCE_VERSIONS.computeIfAbsent(c.getModule(), m -> {
            if (!fromTranslatedJar(c)) return "";
            try (java.io.InputStream in = m.getResourceAsStream("META-INF/legacyconnector/provenance.json")) {
                if (in == null) return "";
                var o = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                return o.has("sourceVersion") ? o.get("sourceVersion").getAsString() : "";
            } catch (java.io.IOException | RuntimeException e) {
                return "";
            }
        });
    }

    private static final java.util.Map<Object, String> BUILT_BY = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * Notes the source version of the translated jar that is building {@code value} now (the nearest such frame), so a plain vanilla object (a
     * {@code new Item(...)} of a mod) can still be traced to the version that built it. Only called for objects built while their registry is closed.
     */
    public static void noteBuilt(Object value) {
        String v = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk(s -> s.map(StackWalker.StackFrame::getDeclaringClass)
                .filter(LegacyCallers::fromTranslatedJar).findFirst().map(LegacyCallers::sourceVersion).orElse(null));
        if (v != null) BUILT_BY.put(value, v);
    }

    /** The source version {@link #noteBuilt} found for the object, else that of its class's jar. */
    public static String builtBy(Object value) {
        String v = BUILT_BY.get(value);
        return v != null ? v : sourceVersion(value.getClass());
    }
}
