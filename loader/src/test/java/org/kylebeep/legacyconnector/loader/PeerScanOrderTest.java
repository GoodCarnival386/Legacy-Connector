package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.transform.LegacyJarTransformer;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** The scan of a mod set reads the jars side by side but shows their classes to the legacy coremods in one order, on the calling thread. */
class PeerScanOrderTest {
    @TempDir Path temp;

    private LegacyJar jar(int n) throws Exception {
        Path p = temp.resolve("mod-%02d.jar".formatted(n));
        try (var out = new JarOutputStream(Files.newOutputStream(p))) {
            for (String[] c : new String[][] {{"Block", "Base"}, {"Base", null}}) {
                String name = "example/m" + n + "/" + c[0];
                var w = new ClassWriter(0);
                w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, c[1] == null ? "java/lang/Object" : "example/m" + n + "/" + c[1], null);
                w.visitEnd();
                out.putNextEntry(new JarEntry(name + ".class"));
                out.write(w.toByteArray());
                out.closeEntry();
            }
        }
        var j = new LegacyJar(p);
        j.version = LegacyVersion.V1_7_10;
        return j;
    }

    @Test
    void coremodsSeeTheClassesInOneOrder() throws Exception {
        List<LegacyJar> jars = new ArrayList<>();
        List<String> expected = new ArrayList<>();
        for (int n = 10; n < 60; n++) {
            jars.add(jar(n));
            expected.add("example/m" + n + "/Base");
            expected.add("example/m" + n + "/Block");
        }
        for (int round = 0; round < 3; round++) {
            Collections.shuffle(jars, new java.util.Random(round));
            List<String> seen = Collections.synchronizedList(new ArrayList<>());
            Thread caller = Thread.currentThread();
            var transformer = new LegacyJarTransformer(new ShimIndex(Map.of()), getClass().getClassLoader()).patcher((jar, name, bytes) -> {
                assertEquals(caller, Thread.currentThread());
                seen.add(name);
                return bytes;
            });
            assertEquals(100, LegacyModLocator.scanPeers(transformer, jars, LegacyVersion.V1_7_10, List.of()).size());
            assertEquals(expected, seen);
        }
    }
}
