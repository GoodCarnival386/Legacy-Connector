package org.kylebeep.legacyconnector.compat.kubejs.old;

import dev.latvian.mods.kubejs.script.KubeJSContext;
import dev.latvian.mods.kubejs.script.ScriptFile;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptPack;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.NativeJavaObject;
import dev.latvian.mods.rhino.Scriptable;
import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import org.kylebeep.legacyconnector.core.LegacyConfig;
import org.kylebeep.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Scripts of KubeJS for Minecraft 1.14 to 1.20.1 on the native KubeJS of 1.21.1, unedited. Every file is judged by its text ({@link ScriptAge}) as KubeJS
 * evaluates it; an old one is evaluated in a scope of its own ({@link OldScope}), where the old names and calls exist, everything else as KubeJS always
 * does. Files are never written. Setting {@code compat.kubejs.oldScripts}: {@code auto}, {@code all} (every file is old) or {@code none}.
 * Only mixins into KubeJS and Rhino and the KubeJS plugin call this class, so it never loads without KubeJS.
 */
public final class OldScripts {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/KubeJS scripts");
    /** Set by the first old file: until then the hooks in Rhino cost one read of this field. */
    private static volatile boolean active;
    /** Whether the kubejs folder has an old file, asked once per load of a script manager. */
    private static final Map<ScriptManager, Load> LOADS = new WeakHashMap<>();

    /** One load's decision about the folder, and its counts for the log line. */
    private static final class Load {
        KubeJSContext cx;
        boolean folderHasOld;
        final int[] counts = new int[ScriptAge.Kind.values().length];
    }

    private OldScripts() {
    }

    public static boolean active() {
        return active;
    }

    static boolean off() {
        return mode().equals("none");
    }

    private static String mode() {
        String mode = org.kylebeep.legacyconnector.compat.CompatFlags.KUBEJS_OLD_SCRIPTS.get(LegacyConfig.currentValue("compat.kubejs.oldScripts", "auto")).trim().toLowerCase(java.util.Locale.ROOT);
        return mode.equals("all") || mode.equals("none") ? mode : "auto";
    }

    /** {@code ScriptFile.load}'s evaluation of a file. */
    public static Object evaluate(ScriptFile file, KubeJSContext cx, Scriptable scope, String source, String name, int line, java.util.function.Supplier<Object> natively) {
        if (!runsOld(file, cx, source)) return natively.get();
        OldScope old;
        try {
            old = OldScope.create(cx, scope);
            active = true;
        } catch (RuntimeException | LinkageError e) {
            LOG.error("The old KubeJS calls could not be set up; {} runs as a 1.21.1 script", name, e);
            return natively.get();
        }
        return old.run(source, name, line);
    }

    private static boolean runsOld(ScriptFile file, KubeJSContext cx, String source) {
        String mode = mode();
        if (mode.equals("none")) return false;
        Load load = load(file.pack, cx);
        String marker = file.getProperty("legacyconnector", "");
        if (marker.isEmpty() && inOldFolder(inKubeJS(file.info.path))) marker = "old";
        ScriptAge.Verdict v = ScriptAge.judge(source.split("\n", -1), marker);
        load.counts[v.kind().ordinal()]++;
        if (v.kind() == ScriptAge.Kind.UNCLEAR) {
            cx.getConsole().info("Legacy Connector: " + file.info.location + " has calls of old and new KubeJS versions (" + v.reason()
                    + "); it runs as a 1.21.1 script. A first line '// legacyconnector: old' runs it as an old one");
        }
        if (mode.equals("all")) return v.kind() != ScriptAge.Kind.NEW || !v.reason().contains("legacyconnector line");
        return ScriptAge.inOldScope(v.kind(), load.folderHasOld);
    }

    private static synchronized Load load(ScriptPack pack, KubeJSContext cx) {
        Load load = LOADS.computeIfAbsent(pack.manager, k -> new Load());
        if (load.cx != cx) {
            load.cx = cx;
            java.util.Arrays.fill(load.counts, 0);
            load.folderHasOld = folderHasOld(dev.latvian.mods.kubejs.KubeJSPaths.DIRECTORY);
        }
        return load;
    }

    /** After a manager's scripts ran: one line with what they were. */
    public static synchronized void loaded(ScriptManager manager) {
        Load load = LOADS.get(manager);
        if (load == null || load.cx == null) return;
        int[] n = load.counts;
        if (load.folderHasOld || mode().equals("all")) {
            manager.scriptType.console.info("Legacy Connector: scripts by the KubeJS version they were written for: " + n[ScriptAge.Kind.OLD.ordinal()] + " old, "
                    + n[ScriptAge.Kind.NEW.ordinal()] + " new, " + n[ScriptAge.Kind.NEUTRAL.ordinal()] + " neutral (run with the old ones), "
                    + n[ScriptAge.Kind.UNCLEAR.ordinal()] + " unclear (run as new)");
        }
    }

    /** Whether any script under the {@code kubejs} folder is an old one. */
    static boolean folderHasOld(Path kubejs) {
        if (!Files.isDirectory(kubejs)) return false;
        try (Stream<Path> files = Files.walk(kubejs, 12, FileVisitOption.FOLLOW_LINKS)) {
            return files.filter(p -> p.toString().endsWith(".js") && isScript(kubejs.relativize(p).toString().replace('\\', '/'))).anyMatch(p -> inOldFolder(kubejs.relativize(p).toString().replace('\\', '/')) || isOld(p));
        } catch (IOException | java.io.UncheckedIOException e) {
            return false;
        }
    }

    /** A script folder of any version: {@code *_scripts/}, 1.14's {@code startup/} and {@code client/}, its server scripts under {@code data/<ns>/kubejs/}. */
    static boolean isScript(String path) {
        return path.matches("(?:startup|server|client)_scripts/.*") || inOldFolder(path);
    }

    /** A folder only KubeJS for 1.14 and 1.15 read scripts from: what lies there is old whatever it says. */
    static boolean inOldFolder(String path) {
        return path.matches("startup/.*|(?:data|assets)/[^/]+/kubejs/.*");
    }

    private static String inKubeJS(Path script) {
        return dev.latvian.mods.kubejs.KubeJSPaths.DIRECTORY.relativize(script).toString().replace('\\', '/');
    }

    /** Before a manager reads its folder: the scripts of 1.14 and 1.15 where those versions kept them, which KubeJS does not read any more. */
    static void oldFolders(ScriptManager manager) {
        Path kubejs = dev.latvian.mods.kubejs.KubeJSPaths.DIRECTORY;
        if (off() || !Files.isDirectory(kubejs)) return;
        switch (manager.scriptType) {
            case STARTUP -> oldFolder(manager, "startup", kubejs.resolve("startup"));
            case SERVER -> namespaces(manager, kubejs.resolve("data"));
            case CLIENT -> namespaces(manager, kubejs.resolve("assets"));
        }
    }

    private static void namespaces(ScriptManager manager, Path root) {
        if (!Files.isDirectory(root)) return;
        try (Stream<Path> dirs = Files.list(root)) {
            for (Path ns : dirs.sorted().toList()) oldFolder(manager, ns.getFileName().toString(), ns.resolve("kubejs"));
        } catch (IOException e) {
            LOG.error("{} cannot be read", root, e);
        }
    }

    private static void oldFolder(ScriptManager manager, String namespace, Path dir) {
        if (!Files.isDirectory(dir)) return;
        ScriptPack pack = new ScriptPack(manager, new dev.latvian.mods.kubejs.script.ScriptPackInfo(namespace, "old/"));
        manager.collectScripts(pack, dir, "");
        List<String> listed = listed(dir.resolve("scripts.json"));
        for (var info : pack.info.scripts) {
            if (listed != null && !listed.contains(info.file)) continue;
            try {
                ScriptFile file = new ScriptFile(pack, info);
                if (file.skipLoading().isEmpty()) pack.scripts.add(file);
            } catch (Exception e) {
                manager.scriptType.console.error("Failed to pre-load script file '" + info.location + "'", e);
            }
        }
        if (!pack.scripts.isEmpty()) manager.packs.put("old/" + namespace, pack);
    }

    /** 1.14 read only the files its scripts.json names; null without one (1.15 read all). */
    static List<String> listed(Path json) {
        if (!Files.isRegularFile(json)) return null;
        try {
            List<String> out = new java.util.ArrayList<>();
            for (var e : com.google.gson.JsonParser.parseString(Files.readString(json)).getAsJsonObject().getAsJsonArray("scripts")) {
                out.add(e.getAsJsonObject().get("file").getAsString());
            }
            return out;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static boolean isOld(Path script) {
        try {
            List<String> lines = Files.readAllLines(script);
            String marker = "";
            for (String l : lines) {
                String t = l.trim().replace(" ", "");
                if (t.startsWith("//legacyconnector:")) marker = t.substring("//legacyconnector:".length());
            }
            return ScriptAge.judge(lines.toArray(String[]::new), marker).kind() == ScriptAge.Kind.OLD;
        } catch (IOException e) {
            return false;
        }
    }

    static void report(String subject, String detail) {
        LegacyProblems.record(LegacyProblems.Kind.OLD_SCRIPT, "kubejs", subject, detail);
    }

    // ---- hooks in Rhino and KubeJS --------------------------------------------------------------------------------------------------------------------

    /** Before {@code NativeJavaObject.get}: the value of a member an old script means differently, or null to go on. */
    public static Object replaced(NativeJavaObject o, Context cx, String name) {
        if (!active) return null;
        OldScope scope = OldScope.of(cx);
        if (scope == null || !scope.members.replacedNames.contains(name)) return null;
        OldMembers.Found f = scope.members.replacement(o.unwrap(), name);
        return f == null || !scope.calling(cx, false) ? null : value(f, cx, o);
    }

    /** After {@code NativeJavaObject.get} found nothing: the member as an old script knows it, or null. */
    public static Object missing(NativeJavaObject o, Context cx, String name) {
        if (!active) return null;
        OldScope scope = OldScope.of(cx);
        if (scope == null) return null;
        Object java = o.unwrap();
        if (java instanceof dev.latvian.mods.kubejs.recipe.KubeRecipe recipe && OldHost.recipeHas(recipe, name)) return null;
        OldMembers.Found f = scope.members.addition(java, name);
        if (f == null && !OldHost.answersAnything(java)) return null;
        if (!scope.calling(cx, true)) return null;
        return f != null ? value(f, cx, o) : OldHost.noSuchCall(scope, java, name);
    }

    /** {@code NativeJavaObject.put}: true when an old property's setter took the value. */
    public static boolean put(NativeJavaObject o, Context cx, String name, Object value) {
        if (!active) return false;
        OldScope scope = OldScope.of(cx);
        var setter = scope == null ? null : scope.members.setter(o.unwrap(), name);
        if (setter == null || !scope.calling(cx, false)) return false;
        setter.call(cx, scope.api, o, new Object[] {value});
        return true;
    }

    private static Object value(OldMembers.Found f, Context cx, NativeJavaObject o) {
        return f.property() ? f.function().call(cx, o.getParentScope(), o, new Object[0]) : f.function();
    }

    private static OldScope caller(Context cx) {
        if (!active) return null;
        OldScope scope = OldScope.of(cx);
        return scope != null && scope.calling(cx, true) ? scope : null;
    }

    public static Object item(Context cx, Object from) {
        return from == null || caller(cx) == null ? from : OldValues.item(cx, from);
    }

    public static Object ingredient(Context cx, Object from) {
        OldScope scope = from == null ? null : caller(cx);
        return scope == null ? from : OldValues.ingredient(cx, from, scope.callingBefore119(cx));
    }

    public static Object fluid(Context cx, Object from) {
        return from == null || caller(cx) == null ? from : OldValues.fluid(cx, from);
    }

    /** {@code Java.loadClass} of an old script: the name the class has now. */
    public static String className(Context cx, String name) {
        return name == null || caller(cx) == null ? name : OldHost.className(name);
    }
}
