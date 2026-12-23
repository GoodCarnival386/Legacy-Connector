package org.kylepitcock.legacyconnector.loader.fabric;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.ModLoadingIssue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric mods that ended the last start. Sinytra Connector stops the whole game when it cannot transform one jar, when a mixin has no place or when an
 * entrypoint throws, and says so in FML's loading errors. When the game closes with such errors, the jars they name are noted in
 * {@code .legacyconnector/fabric-failed.tsv}, and the next start leaves them out with a line in the report ({@code versions.fabric1201.leaveOutFailed}).
 *
 * <p>A jar gets another try when it, Legacy Connector or, after a missing class or dependency, the set of installed files changes. A mod that has once
 * finished loading in this game folder is never left out: a world may hold its blocks, which would be lost without it.
 */
final class FailedStarts {
    static final String FILE = "fabric-failed.tsv";
    /** Written by the runtime at the end of loading (Forge1201Runtime): one id per line. */
    static final String WORKED = "fabric-worked.txt";
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    private static final Pattern JAR = Pattern.compile("(?:Error transforming file|Mod file)\\s+(?:\u00a7.)?([^\\s\u00a7]+)");
    private static final Pattern ID = Pattern.compile("provided by '([^']+)'|(?m:^)\\W*Mod '[^'\\n]*' \\(([\\w-]+)\\) \\S+ requires| from mod ([\\w-]+)");
    private static final Pattern MISSING = Pattern.compile("ClassNotFoundException|NoClassDefFoundError| requires |depend");

    private final Path dir;
    private final String build, installed;
    private final Map<String, String> reasons = new HashMap<>();
    private final Set<String> worked = new HashSet<>();

    /**
     * @param dir       {@code .legacyconnector}
     * @param installed what stands for the set of installed files
     */
    FailedStarts(Path dir, String build, String installed) {
        this.dir = dir;
        this.build = build == null ? "" : build.strip();
        this.installed = installed;
        for (String l : lines(dir.resolve(WORKED))) worked.add(l.strip());
        for (String l : lines(dir.resolve(FILE))) {
            String[] p = l.split("\t", 4);
            if (p.length == 4 && p[1].equals(this.build) && (p[2].equals("-") || p[2].equals(installed))) reasons.put(p[0], p[3]);
        }
    }

    /** Why the jar stays out of this start, or null. */
    String reason(Path jar, String id) {
        String why = reasons.get(identity(jar));
        if (why == null) return null;
        if (!worked.contains(key(id))) return "it ended the last start (" + why + "); it is tried again after an update of it or of Legacy Connector, "
                + "or when .legacyconnector/" + FILE + " is deleted";
        LOG.warn("Legacy Connector: {} ended the last start ({}). It is loaded again because it has worked here before and a world may hold its content;"
                + " take the jar out yourself to start without it", jar.getFileName(), why);
        return null;
    }

    /** Notes the mods the loading errors name when the game closes. */
    void watch(Map<Path, String> ids) {
        if (ids.isEmpty()) return;
        Map<Path, String> jars = new LinkedHashMap<>(ids);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                note(issues(), jars);
            } catch (IOException | RuntimeException | LinkageError e) {
                // the game is closing; the next start fails with the same message instead
            }
        }, "LegacyConnector-fabric-failed"));
    }

    void note(List<String> issues, Map<Path, String> jars) throws IOException {
        Map<Path, String> failed = blamed(issues, jars);
        if (failed.isEmpty()) return;
        Set<String> names = new HashSet<>();
        for (Path jar : failed.keySet()) names.add(identity(jar));
        List<String> out = new ArrayList<>();
        for (String l : lines(dir.resolve(FILE))) if (!names.contains(l.split("\t", 2)[0])) out.add(l);
        failed.forEach((jar, why) -> out.add(identity(jar) + "\t" + build + "\t" + (MISSING.matcher(why).find() ? installed : "-") + "\t" + why));
        Files.createDirectories(dir);
        Files.write(dir.resolve(FILE), out, StandardCharsets.UTF_8);
    }

    /** The jars the errors name, with the error in one line. */
    static Map<Path, String> blamed(List<String> issues, Map<Path, String> jars) {
        Map<Path, String> out = new LinkedHashMap<>();
        for (String issue : issues) {
            Set<String> files = new HashSet<>(), mods = new HashSet<>();
            for (Matcher m = JAR.matcher(issue); m.find(); ) files.add(m.group(1).split("\\$", 2)[0].replaceFirst("\\.jar$", ""));
            for (Matcher m = ID.matcher(issue); m.find(); ) for (int i = 1; i <= 3; i++) if (m.group(i) != null) mods.add(key(m.group(i)));
            jars.forEach((jar, id) -> {
                if (files.contains(jar.getFileName().toString().replaceFirst("\\.jar$", "")) || mods.contains(key(id))) out.putIfAbsent(jar, shortened(issue));
            });
        }
        return out;
    }

    /** The errors FML shows, each with the messages of its causes, the last cause at the end. */
    private static List<String> issues() {
        List<String> out = new ArrayList<>();
        for (ModLoadingIssue i : ModLoader.getLoadingErrors()) {
            StringBuilder sb = new StringBuilder(i.translationKey());
            for (Object a : i.translationArgs()) if (!(a instanceof Throwable)) sb.append('\n').append(a);
            Throwable t = i.cause();
            for (int depth = 0; t != null && depth < 16; depth++, t = t.getCause()) sb.append('\n').append(t);
            out.add(sb.toString());
        }
        return out;
    }

    private static String shortened(String issue) {
        String text = issue.replaceAll("\u00a7.", "").strip();
        int mixins = text.indexOf("has failing mixins");
        String last = mixins >= 0 ? text.substring(mixins) : text.substring(text.lastIndexOf('\n') + 1);
        last = last.replaceAll("[\\s\\p{Cntrl}]+", " ").strip();
        return last.length() > 200 ? last.substring(0, 200) + "..." : last;
    }

    private static String identity(Path jar) {
        try {
            return jar.getFileName().toString().replaceAll("\\p{Cntrl}", "?") + "|" + Files.size(jar) + "|" + Files.getLastModifiedTime(jar).toMillis();
        } catch (IOException e) {
            return jar.getFileName() + "|?";
        }
    }

    private static String key(String id) {
        return id.replace('-', '_');
    }

    private static List<String> lines(Path file) {
        try {
            return Files.isRegularFile(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }
}
