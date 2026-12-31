package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModFileLookupTest {
    @TempDir
    Path dir;

    /** A jar without entries for its folders, as many tools write them. */
    private FileSystem jar(String name, String... entries) throws Exception {
        Path file = dir.resolve(name);
        try (var out = new ZipOutputStream(Files.newOutputStream(file))) {
            for (String e : entries) {
                out.putNextEntry(new ZipEntry(e));
                out.write(name.getBytes());
                out.closeEntry();
            }
        }
        return FileSystems.newFileSystem(file);
    }

    private static Path walk(List<FileSystem> files, String path) {
        for (FileSystem f : files) if (Files.isRegularFile(f.getPath(path))) return f.getPath(path);
        return null;
    }

    @Test
    void theAnswerIsThatOfAWalkOverAllFiles() throws Exception {
        String[] paths = {"Root.class", "a/One.class", "a/Two.class", "a/b/One.class", "a/b/c/Deep.class", "z/One.class", "a/b.class"};
        Random random = new Random(7);
        List<FileSystem> files = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            files.add(jar("mod" + i + ".jar", java.util.Arrays.stream(paths).filter(p -> random.nextInt(4) == 0).toArray(String[]::new)));
        }
        var lookup = new ModFileLookup<>(files, (f, p) -> f.getPath(p));
        for (int round = 0; round < 2; round++) {
            for (String path : List.of("Root.class", "a/One.class", "a/Two.class", "a/b/One.class", "a/b/c/Deep.class", "z/One.class", "a/b.class", "a/b", "a", "none/X.class", "a/X.class")) {
                var hit = lookup.find(path);
                Path expected = walk(files, path);
                assertEquals(expected, hit == null ? null : hit.path(), path);
                if (hit != null) assertSame(expected.getFileSystem(), hit.file(), path);
            }
        }
        for (FileSystem f : files) f.close();
    }

    @Test
    void aFileWithoutTheFolderIsAskedOnce() throws Exception {
        List<FileSystem> files = new ArrayList<>();
        for (int i = 0; i < 20; i++) files.add(jar("other" + i + ".jar", "other" + i + "/A.class"));
        files.add(jar("mine.jar", "mine/A.class", "mine/B.class"));
        int[] asked = {0};
        var lookup = new ModFileLookup<>(files, (f, p) -> {
            asked[0]++;
            return f.getPath(p);
        });
        for (int i = 0; i < 100; i++) {
            assertEquals("mine.jar", Files.readString(lookup.find("mine/A.class").path()));
            assertEquals("mine.jar", Files.readString(lookup.find("mine/B.class").path()));
        }
        assertEquals(21 + 200, asked[0]);
        for (FileSystem f : files) f.close();
    }

    @Test
    void aFileWhoseFolderCannotBeAskedIsStillAskedForThePath() throws Exception {
        FileSystem first = jar("first.jar", "a/One.class");
        FileSystem second = jar("second.jar", "a/One.class");
        var lookup = new ModFileLookup<>(List.of(first, second), (f, p) -> {
            if (f == first && p.equals("a")) throw new IllegalStateException("no folders here");
            return f.getPath(p);
        });
        assertSame(first, lookup.find("a/One.class").file());
        assertNull(lookup.find("a/Two.class"));
        first.close();
        second.close();
    }

    @Test
    void aClassIsReadOncePerScanAndForgottenAfterIt() {
        int[] read = {0};
        ClassLoader counting = new ClassLoader(ModFileLookupTest.class.getClassLoader()) {
            @Override
            public InputStream getResourceAsStream(String name) {
                if (name.startsWith("oldmod/")) read[0]++;
                return name.startsWith("oldmod/") ? new java.io.ByteArrayInputStream(tiny(name.substring(0, name.length() - 6))) : super.getResourceAsStream(name);
            }
        };
        var first = CraftingStations.scanned("oldmod.Bench", counting);
        assertTrue(first != null);
        for (int i = 0; i < 50; i++) assertSame(first, CraftingStations.scanned("oldmod.Bench", counting));
        assertEquals(1, read[0]);
        assertTrue(CraftingStations.scansHeld() > 0);
        CraftingStations.find(List.of());
        assertEquals(0, CraftingStations.scansHeld());
        CraftingStations.scanned("oldmod.Bench", counting);
        assertEquals(2, read[0]);
        CraftingStations.findSmelters(List.of());
        assertEquals(0, CraftingStations.scansHeld());
    }

    private static byte[] tiny(String name) {
        var w = new org.objectweb.asm.ClassWriter(0);
        w.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        w.visitEnd();
        return w.toByteArray();
    }
}
