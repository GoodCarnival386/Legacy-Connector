package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A coremod's container gets the mods' annotations before a class is transformed (LambdaLib 2's transformer works on the classes it finds there). */
class CoremodConstructionTest {
    private static final Map<String, String> SOURCES = Map.of(
            // Guava's annotation, which is not on this test's compile class path (it is found by its name)
            "com/google/common/eventbus/Subscribe", """
                    package com.google.common.eventbus;
                    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME) public @interface Subscribe {}""",
            "net/minecraftforge/fml/common/event/FMLConstructionEvent", """
                    package net.minecraftforge.fml.common.event;
                    public class FMLConstructionEvent {
                        private final Object[] data;
                        public FMLConstructionEvent(Object... data) { this.data = data; }
                        public net.minecraftforge.fml.common.discovery.ASMDataTable getASMHarvestedData() { return (net.minecraftforge.fml.common.discovery.ASMDataTable) data[1]; }
                    }""",
            "net/minecraftforge/fml/common/discovery/ASMDataTable", """
                    package net.minecraftforge.fml.common.discovery;
                    public class ASMDataTable { public final java.util.List<String> seen = new java.util.ArrayList<>(); }""",
            "net/minecraftforge/fml/common/discovery/ModCandidate", """
                    package net.minecraftforge.fml.common.discovery;
                    public class ModCandidate { final java.io.File file; public ModCandidate(java.io.File file) { this.file = file; } }""",
            "net/minecraftforge/fml/common/discovery/asm/ASMModParser", """
                    package net.minecraftforge.fml.common.discovery.asm;
                    import net.minecraftforge.fml.common.discovery.*;
                    public class ASMModParser {
                        private final String text;
                        public ASMModParser(java.io.InputStream in) throws java.io.IOException { text = new String(in.readAllBytes()); if (text.isEmpty()) throw new IllegalArgumentException(); }
                        public void sendToTable(ASMDataTable table, ModCandidate candidate) { table.seen.add(text); }
                    }""",
            "test/Reads", """
                    package test;
                    import net.minecraftforge.fml.common.event.FMLConstructionEvent;
                    public class Reads {
                        public static java.util.List<String> seen;
                        @com.google.common.eventbus.Subscribe public void construct(FMLConstructionEvent event) { seen = event.getASMHarvestedData().seen; }
                        public void notSubscribed(FMLConstructionEvent event) { throw new IllegalStateException(); }
                    }""",
            "test/SetsUpTheGame", """
                    package test;
                    public class SetsUpTheGame {
                        @com.google.common.eventbus.Subscribe public void construct(net.minecraftforge.fml.common.event.FMLConstructionEvent event) { throw new IllegalStateException(); }
                    }""");

    @Test
    void theContainerThatAsksForTheAnnotationsGetsThem(@TempDir Path dir) throws Throwable {
        List<String> args = new ArrayList<>(List.of("-proc:none", "-d", dir.toString()));
        for (var e : SOURCES.entrySet()) {
            Path file = dir.resolve("src").resolve(e.getKey() + ".java");
            Files.createDirectories(file.getParent());
            Files.writeString(file, e.getValue());
            args.add(file.toString());
        }
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(String[]::new)));
        Path jar = dir.resolve("mod.jar");
        try (var out = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (String[] entry : new String[][] {{"a/One.class", "one"}, {"a/Broken.class", ""}, {"a/readme.txt", "text"}, {"b/Two.class", "two"}}) {
                out.putNextEntry(new ZipEntry(entry[0]));
                out.write(entry[1].getBytes());
                out.closeEntry();
            }
        }
        try (var loader = new URLClassLoader(new URL[] {dir.toUri().toURL()}, getClass().getClassLoader())) {
            // a handler that does not read the annotations sets up the running game: it is left to the runtime
            assertTrue(CoremodConstruction.handlers(loader.loadClass("test.SetsUpTheGame")).isEmpty());
            Class<?> container = loader.loadClass("test.Reads");
            var handlers = CoremodConstruction.handlers(container);
            assertEquals(1, handlers.size());
            CoremodConstruction.send(container.getConstructor().newInstance(), handlers, CoremodConstruction.table(List.of(jar, dir.resolve("absent.jar")), loader));
            assertEquals(List.of("one", "two"), container.getField("seen").get(null));
        }
    }
}
