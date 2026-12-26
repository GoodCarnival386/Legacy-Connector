package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyModDecl;

/** {@link MixinQueue}: a mod's own conditions for its mixin configs and mixins, as FermiumBooter 1.7 asks them (#769). */
class MixinQueueTest {
    @TempDir Path dir;

    private static final Map<String, String> LIBRARY = Map.ofEntries(
            Map.entry("fermiumbooter.FermiumRegistryAPI", """
                package fermiumbooter; import java.util.*; import java.util.function.Supplier;
                public abstract class FermiumRegistryAPI {
                  private static HashMap<String, List<Supplier<Boolean>>> early = new HashMap<>(), late = new HashMap<>();
                  public static void enqueueMixin(boolean l, String c, Supplier<Boolean> s) { (l ? late : early).computeIfAbsent(c, k -> new ArrayList<>()).add(s); }
                  public static boolean isModPresent(String id) { return fermiumbooter.util.FermiumJarScanner.isModPresent(id); }
                  public static boolean isModVersionInRange(String id, String r) { return fermiumbooter.util.FermiumJarScanner.isModVersionInRange(id, r); }
                  public static HashMap<String, List<Supplier<Boolean>>> getEarlyMixins() { return early; }
                  public static HashMap<String, List<Supplier<Boolean>>> getLateMixins() { return late; }
                  public static List<String> getRejectMixins() { return new ArrayList<>(); }
                }"""),
            Map.entry("fermiumbooter.util.FermiumJarScanner", """
                package fermiumbooter.util;
                public abstract class FermiumJarScanner {
                  public static boolean isModPresent(String id) { handleCaching(); return false; }
                  public static boolean isModVersionInRange(String id, String r) { handleCaching(); return false; }
                  public static void handleCaching() { throw new IllegalStateException("scans the mods folder"); }
                }"""),
            Map.entry("fermiumbooter.annotations.MixinConfig", """
                package fermiumbooter.annotations; import java.lang.annotation.*;
                @Retention(RetentionPolicy.RUNTIME) public @interface MixinConfig { String name(); boolean classloadEarly() default false;
                  @Retention(RetentionPolicy.RUNTIME) @interface ConfigToggle { String file(); String category() default ""; String name(); boolean defaultEnabled() default true; } }"""),
            Map.entry("fermiumbooter.FermiumMixinPlugin", """
                package fermiumbooter;
                public class FermiumMixinPlugin implements org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin {
                  public void onLoad(String p) { throw new IllegalStateException("the real one"); }
                  public boolean shouldApplyMixin(String t, String m) { throw new IllegalStateException("the real one"); } }"""),
            Map.entry("org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin",
                    "package org.spongepowered.asm.mixin.extensibility; public interface IMixinConfigPlugin { void onLoad(String p); boolean shouldApplyMixin(String t, String m); }"),
            Map.entry("org.spongepowered.asm.mixin.Mixin", "package org.spongepowered.asm.mixin; public @interface Mixin { Class<?>[] value() default {}; String[] targets() default {}; }"),
            Map.entry("org.spongepowered.asm.service.IClassBytecodeProvider",
                    "package org.spongepowered.asm.service; public interface IClassBytecodeProvider { org.objectweb.asm.tree.ClassNode getClassNode(String n) throws ClassNotFoundException, java.io.IOException; }"),
            Map.entry("org.spongepowered.asm.service.IMixinService", "package org.spongepowered.asm.service; public interface IMixinService { IClassBytecodeProvider getBytecodeProvider(); }"),
            Map.entry("org.spongepowered.asm.service.MixinService",
                    "package org.spongepowered.asm.service; public final class MixinService { public static IMixinService getService() { throw new IllegalStateException(\"wrong classloader\"); } }"));

    private static final Map<String, String> MOD = Map.of(
            "mod.Since", "package mod; public @interface Since { String value(); }",
            "mod.Config", """
                package mod; import fermiumbooter.FermiumRegistryAPI;
                @fermiumbooter.annotations.MixinConfig(name = "mod", classloadEarly = true) public class Config {
                  public static boolean feature = false;
                  static { FermiumRegistryAPI.enqueueMixin(false, "mixins.mod.json", () -> true);
                    FermiumRegistryAPI.enqueueMixin(false, "mixins.mod.feature.json", () -> feature);
                    FermiumRegistryAPI.enqueueMixin(true, "mixins.mod.other.json", () -> FermiumRegistryAPI.isModPresent("othermod"));
                    FermiumRegistryAPI.enqueueMixin(true, "mixins.mod.absent.json", () -> FermiumRegistryAPI.isModPresent("absent"));
                    FermiumRegistryAPI.enqueueMixin(true, "mixins.mod.broken.json", () -> { throw new IllegalStateException("x"); }); } }""",
            "mod.Plugin", """
                package mod; import org.objectweb.asm.tree.*;
                public class Plugin extends fermiumbooter.FermiumMixinPlugin {
                  @Override public boolean shouldApplyMixin(String t, String m) {
                    try { ClassNode n = org.spongepowered.asm.service.MixinService.getService().getBytecodeProvider().getClassNode(m);
                      if (n.invisibleAnnotations != null) for (AnnotationNode a : n.invisibleAnnotations) if (a.desc.equals("Lmod/Since;")
                          && !fermiumbooter.FermiumRegistryAPI.isModVersionInRange("othermod", (String) a.values.get(1))) return false;
                    } catch (Exception e) { throw new RuntimeException(e); }
                    return super.shouldApplyMixin(t, m); } }""",
            "mod.Target", "package mod; public class Target {}",
            "mod.mixin.Latest", "package mod.mixin; @mod.Since(\"[1.10.9,)\") @org.spongepowered.asm.mixin.Mixin(mod.Target.class) public abstract class Latest {}",
            "mod.mixin.Legacy", "package mod.mixin; @mod.Since(\"(,1.10.0)\") @org.spongepowered.asm.mixin.Mixin(mod.Target.class) public abstract class Legacy {}",
            "mod.mixin.Any", "package mod.mixin; @org.spongepowered.asm.mixin.Mixin(mod.Target.class) public abstract class Any {}",
            "mod.mixin.Toggled", "package mod.mixin; @fermiumbooter.annotations.MixinConfig.ConfigToggle(file = \"mod\", category = \"general.Fixes\", name = \"A Fix\")"
                    + " @org.spongepowered.asm.mixin.Mixin(mod.Target.class) public abstract class Toggled {}");

    @AfterEach
    void reset() {
        MixinToggleConfigs.configure(null);
    }

    @Test
    void theModsConditionsDecide() throws Exception {
        MixinToggleConfigs.configure(dir);
        MixinQueue.Decisions d = ask("1.10.9");
        assertEquals(Set.of("mixins.mod.feature.json", "mixins.mod.absent.json"), d.off(), d.notes().toString());
        assertEquals(Map.of("mixins.mod.json", Set.of("Legacy")), d.refused(), d.notes().toString());
        assertEquals(1, d.notes().size(), d.notes().toString());
        assertTrue(d.notes().getFirst().contains("mixins.mod.broken.json"));
    }

    @Test
    void anotherVersionOfTheTargetModAndASwitchedOffFix() throws Exception {
        Files.createDirectories(dir.resolve("config"));
        Files.writeString(dir.resolve("config/mod.cfg"), "general {\n    Fixes {\n        B:\"A Fix\"=false\n    }\n}\n");
        MixinToggleConfigs.configure(dir);
        assertEquals(Map.of("mixins.mod.json", Set.of("Latest", "Toggled")), ask("1.9.21").refused());
    }

    @Test
    void aJarWithoutTheBooterIsNotAsked() throws Exception {
        Path jar = dir.resolve("plain.jar");
        try (var out = new java.util.zip.ZipOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new java.util.zip.ZipEntry("mod/Target.class"));
            out.write(compile(MOD).get("mod/Target.class"));
        }
        assertTrue(MixinQueue.classesOf(jar).isEmpty());
        assertFalse(MixinQueue.booter("mod.Plugin"));
        assertTrue(MixinQueue.booter("fermiumbooter.FermiumLoadingPlugin"));
    }

    private static MixinQueue.Decisions ask(String version) throws Exception {
        Map<String, byte[]> all = compile(MOD), mod = new HashMap<>(), library = new HashMap<>();
        all.forEach((name, bytes) -> (name.startsWith("mod/") ? mod : library).put(name, bytes));
        mod.put("mixins.mod.json", "{\"package\":\"mod.mixin\",\"plugin\":\"mod.Plugin\",\"mixins\":[\"Latest\",\"Legacy\",\"Any\"],\"client\":[\"Toggled\"]}".getBytes(StandardCharsets.UTF_8));
        ClassLoader coremods = new ClassLoader(MixinQueueTest.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                String file = name.replace('.', '/') + ".class";
                byte[] b = library.containsKey(file) ? library.get(file) : mod.get(file);
                if (b == null) return super.loadClass(name, resolve);
                synchronized (getClassLoadingLock(name)) {
                    Class<?> c = findLoadedClass(name);
                    byte[] a = MixinQueue.answers(b);
                    return c != null ? c : defineClass(name, a, 0, a.length);
                }
            }
        };
        LegacyModDecl other = new LegacyModDecl();
        other.legacyId = "othermod";
        other.name = "Other Mod";
        other.version = version;
        return new MixinQueue(coremods, (name, bytes) -> bytes).decide(mod, LegacyModSet.of("othermod"::equals, List.of(other), "1.12.2"));
    }

    private static Map<String, byte[]> compile(Map<String, String> mod) {
        Map<String, String> sources = new HashMap<>(LIBRARY);
        sources.putAll(mod);
        Map<String, byte[]> out = new HashMap<>();
        var compiler = ToolProvider.getSystemJavaCompiler();
        var files = new javax.tools.ForwardingJavaFileManager<>(compiler.getStandardFileManager(null, null, null)) {
            @Override
            public JavaFileObject getJavaFileForOutput(Location l, String name, JavaFileObject.Kind kind, javax.tools.FileObject sibling) {
                return new SimpleJavaFileObject(URI.create("mem:///" + name.replace('.', '/') + ".class"), kind) {
                    @Override
                    public java.io.OutputStream openOutputStream() {
                        return new ByteArrayOutputStream() {
                            @Override
                            public void close() {
                                out.put(name.replace('.', '/') + ".class", toByteArray());
                            }
                        };
                    }
                };
            }
        };
        List<JavaFileObject> units = sources.entrySet().stream().map(e -> (JavaFileObject) new SimpleJavaFileObject(
                URI.create("mem:///" + e.getKey().replace('.', '/') + ".java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignore) {
                return e.getValue();
            }
        }).collect(Collectors.toList());
        String asm = System.getProperty("java.class.path") + java.io.File.pathSeparator
                + codeSourcePath(org.objectweb.asm.tree.ClassNode.class) + java.io.File.pathSeparator
                + codeSourcePath(org.objectweb.asm.ClassReader.class);
        var errors = new java.io.StringWriter();
        assertTrue(compiler.getTask(errors, files, null, List.of("-proc:none", "-classpath", asm), null, units).call(), errors.toString());
        return out;
    }

    private static String codeSourcePath(Class<?> type) {
        try {
            var location = type.getProtectionDomain().getCodeSource().getLocation().toURI();
            return Path.of(location).toString();
        } catch (Exception e) {
            throw new AssertionError("Cannot locate " + type.getName(), e);
        }
    }
}
