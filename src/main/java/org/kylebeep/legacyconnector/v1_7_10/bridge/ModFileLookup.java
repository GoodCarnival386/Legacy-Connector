package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Finds the first of many mod files that holds a path, as a walk over all of them does, but asks each file only once per folder: the files that do not have the
 * folder cannot have the path. A reader of many class files otherwise asks every mod file of the pack for every class.
 *
 * <p>For one scan on one thread; the files must not change while it is used.
 */
final class ModFileLookup<F> {
    /** A mod file and the path in it. */
    record Hit<F>(F file, Path path) {}

    private final List<F> files;
    private final BiFunction<F, String, Path> resolve;
    private final Map<String, List<F>> byFolder = new HashMap<>();

    ModFileLookup(List<F> files, BiFunction<F, String, Path> resolve) {
        this.files = List.copyOf(files);
        this.resolve = resolve;
    }

    /** The first file, in the order given, in which {@code path} is a regular file; null when none has it. */
    Hit<F> find(String path) {
        int slash = path.lastIndexOf('/');
        for (F file : slash < 0 ? files : byFolder.computeIfAbsent(path.substring(0, slash), this::holders)) {
            Path p = resolve.apply(file, path);
            if (Files.isRegularFile(p)) return new Hit<>(file, p);
        }
        return null;
    }

    private List<F> holders(String folder) {
        List<F> out = new ArrayList<>();
        for (F file : files) {
            boolean may;
            try {
                may = Files.isDirectory(resolve.apply(file, folder));
            } catch (RuntimeException e) {
                may = true; // not known: asked for the path itself, in its turn
            }
            if (may) out.add(file);
        }
        return List.copyOf(out);
    }
}
