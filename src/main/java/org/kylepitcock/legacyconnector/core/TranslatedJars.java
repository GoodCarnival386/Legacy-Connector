package org.kylepitcock.legacyconnector.core;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.kylepitcock.legacyconnector.core.flags.Flags;

/**
 * Reading a translated legacy jar as one archive. With the class-only cache (docs/wiki/Development.md, "Class-only cache") a translated jar
 * holds what the layer wrote and lists in {@link #INDEX} the files the user's jar serves unchanged; the game reads the mod from both through
 * its union filesystem. Code that opens the translated file itself (as a zip) goes through here to see the same entries: the translated
 * jar's, then the listed ones of the user's jar, nothing else of it. Any other file opens as it is.
 */
public final class TranslatedJars {
    /** Same as the loader's {@code OverlayJars.INDEX}. */
    public static final String INDEX = "META-INF/legacyconnector/original-files.tsv";

    private static volatile Map<Path, Path> originals;
    private static final Map<Path, Set<String>> SERVED = new ConcurrentHashMap<>();
    private static final Map<Path, FileSystem> FILESYSTEMS = new ConcurrentHashMap<>();

    private TranslatedJars() {}

    /** The user's jar that serves the unchanged files of the translated {@code jar}, or null (a whole jar, or any other file). */
    public static Path originalOf(Path jar) {
        if (jar == null) return null;
        Map<Path, Path> map = originals;
        if (map == null) {
            map = new HashMap<>();
            String text = Flags.OVERLAY_ORIGINALS.get();
            if (text != null) {
                for (String line : text.split("\n")) {
                    int tab = line.indexOf('\t');
                    if (tab > 0) map.put(Path.of(line.substring(0, tab)), Path.of(line.substring(tab + 1)));
                }
            }
            originals = map;
        }
        if (map.isEmpty()) return null;
        return map.get(jar.toAbsolutePath().normalize());
    }

    /** Reads {@link Flags#OVERLAY_ORIGINALS} again (tests). */
    static void forget() {
        originals = null;
        SERVED.clear();
    }

    /** {@code jar} as one zip: a class-only translation joined with the files its original serves, any other file as it is. */
    public static ZipFile open(Path jar) throws IOException {
        Path original = originalOf(jar);
        return original == null ? new ZipFile(jar.toFile()) : new Joined(jar, original, served(jar));
    }

    public static ZipFile open(File jar) throws IOException {
        return open(jar.toPath());
    }

    /**
     * The path of entry {@code name} of {@code jar} in a zip filesystem (opened once per file and kept): in the translated jar, or for a file
     * its original serves, in the original.
     */
    public static Path entryPath(Path jar, String name) throws IOException {
        Path in = fileSystem(jar).getPath(name);
        Path original = originalOf(jar);
        if (original == null || Files.exists(in) || !served(jar).contains(name)) return in;
        return fileSystem(original).getPath(name);
    }

    private static FileSystem fileSystem(Path jar) throws IOException {
        Path key = jar.toAbsolutePath().normalize();
        FileSystem fs = FILESYSTEMS.get(key);
        if (fs != null && fs.isOpen()) return fs;
        synchronized (FILESYSTEMS) {
            fs = FILESYSTEMS.get(key);
            if (fs == null || !fs.isOpen()) {
                fs = FileSystems.newFileSystem(key);
                FILESYSTEMS.put(key, fs);
            }
            return fs;
        }
    }

    /** The names {@code jar}'s index lists (empty for a whole jar). */
    static Set<String> served(Path jar) throws IOException {
        Path key = jar.toAbsolutePath().normalize();
        Set<String> names = SERVED.get(key);
        if (names != null) return names;
        try (ZipFile zip = new ZipFile(key.toFile())) {
            names = served(zip);
        }
        SERVED.put(key, names);
        return names;
    }

    static Set<String> served(ZipFile translated) throws IOException {
        ZipEntry entry = translated.getEntry(INDEX);
        if (entry == null) return Set.of();
        String text;
        try (InputStream in = translated.getInputStream(entry)) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Set<String> names = new HashSet<>();
        String[] lines = text.split("\n");
        for (int i = 1; i < lines.length; i++) {
            int b = lines[i].indexOf('\t', lines[i].indexOf('\t') + 1);
            if (b > 0) names.add(lines[i].substring(b + 1));
        }
        return Set.copyOf(names);
    }

    /** The translated jar with the listed files of its original, as one {@link ZipFile}: the translated jar's entries first. */
    private static final class Joined extends ZipFile {
        private final ZipFile original;
        private final Set<String> served;

        Joined(Path translated, Path original, Set<String> served) throws IOException {
            super(translated.toFile());
            try {
                this.original = new ZipFile(original.toFile());
            } catch (IOException | RuntimeException e) {
                super.close();
                throw e;
            }
            this.served = served;
        }

        private boolean fromOriginal(String name) {
            return super.getEntry(name) == null && served.contains(name);
        }

        @Override
        public ZipEntry getEntry(String name) {
            ZipEntry own = super.getEntry(name);
            if (own != null || !served.contains(name)) return own;
            return original.getEntry(name);
        }

        @Override
        public InputStream getInputStream(ZipEntry entry) throws IOException {
            if (!fromOriginal(entry.getName())) return super.getInputStream(entry);
            ZipEntry there = original.getEntry(entry.getName());
            return there == null ? null : original.getInputStream(there);
        }

        private List<ZipEntry> all() {
            List<ZipEntry> out = new ArrayList<>(super.size() + served.size());
            for (Enumeration<? extends ZipEntry> e = super.entries(); e.hasMoreElements(); ) out.add(e.nextElement());
            for (Enumeration<? extends ZipEntry> e = original.entries(); e.hasMoreElements(); ) {
                ZipEntry entry = e.nextElement();
                if (fromOriginal(entry.getName())) out.add(entry);
            }
            return out;
        }

        @Override
        public Enumeration<? extends ZipEntry> entries() {
            return Collections.enumeration(all());
        }

        @Override
        public Stream<? extends ZipEntry> stream() {
            return all().stream();
        }

        @Override
        public int size() {
            return all().size();
        }

        @Override
        public void close() throws IOException {
            try {
                super.close();
            } finally {
                original.close();
            }
        }
    }
}
