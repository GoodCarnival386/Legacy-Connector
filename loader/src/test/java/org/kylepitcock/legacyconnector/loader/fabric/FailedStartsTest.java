package org.kylepitcock.legacyconnector.loader.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FailedStartsTest {
    private static final String TRANSFORM = "fml.modloadingissue.x\n[Connector] Error transforming file \u00a7efirst-1.0.jar\n\u00a7rjava.lang.RuntimeException: Failed\n"
            + "java.lang.NullPointerException: no list";
    private static final String MIXINS = "Found 1 incompatible Fabric mod.\nMod file \u00a7esecond.jar\u00a7r has failing mixins:\n - \u00a7csecond.mixins.json/SlabMixin\u00a77#\u00a73place\u00a7r";
    private static final String ENTRY = "java.lang.RuntimeException: Could not execute entrypoint stage 'main' due to errors, provided by 'third-mod' at 'x.Main'!\n"
            + "java.lang.ClassNotFoundException: lib.Config";

    private static Map<Path, String> jars(Path temp) throws Exception {
        Map<Path, String> out = new LinkedHashMap<>();
        out.put(Files.writeString(temp.resolve("first-1.0.jar"), "1"), "first");
        out.put(Files.writeString(temp.resolve("second.jar"), "2"), "second");
        out.put(Files.writeString(temp.resolve("third-3.jar"), "3"), "third-mod");
        return out;
    }

    @Test
    void theErrorsNameTheJars(@TempDir Path temp) throws Exception {
        Map<Path, String> jars = jars(temp);
        assertEquals(Map.of(temp.resolve("first-1.0.jar"), "java.lang.NullPointerException: no list"), FailedStarts.blamed(List.of(TRANSFORM), jars));
        var mixins = FailedStarts.blamed(List.of(MIXINS), jars);
        assertEquals(java.util.Set.of(temp.resolve("second.jar")), mixins.keySet());
        assertTrue(mixins.values().iterator().next().contains("SlabMixin#place"));
        assertEquals(Map.of(temp.resolve("third-3.jar"), "java.lang.ClassNotFoundException: lib.Config"), FailedStarts.blamed(List.of(ENTRY), jars));
        assertEquals(Map.of(), FailedStarts.blamed(List.of("some other mod failed"), jars));
    }

    @Test
    void aTraceNamesTheModOnlyWhenItsCodeDoesNotFit(@TempDir Path temp) throws Exception {
        Map<Path, String> jars = jars(temp);
        String attach = "java.lang.RuntimeException: java.lang.reflect.InvocationTargetException\n\tat MC-BOOTSTRAP/a.B.c(B.java:1)\n"
                + "Caused by: org.spongepowered.asm.mixin.transformer.throwables.MixinTransformerError: An unexpected critical error was encountered\n"
                + "Caused by: org.spongepowered.asm.mixin.transformer.throwables.MixinPreProcessorException: Attach error for second.mixins.json:EntityMixin from mod second"
                + " during activity: [Transform -> Method m(Lx/Y;)D -> INVOKESTATIC -> net/minecraft/client/Minecraft:]\n"
                + "Caused by: java.lang.ClassNotFoundException: net.minecraft.client.Minecraft\n\tat cpw.mods.cl.X.y(X.java:1)\n";
        assertEquals(java.util.Set.of(temp.resolve("second.jar")), FailedStarts.blamedByTrace(attach, jars).keySet());
        String merged = "java.lang.RuntimeException: java.lang.NoSuchMethodError: 'int x.Y.z()'\n\tat TRANSFORMER/first@1/a.B.c(B.java:1)\n"
                + "Caused by: java.lang.NoSuchMethodError: 'int x.Y.z()'\n"
                + "\tat TRANSFORMER/minecraft@1.21.1/net.minecraft.core.Registry.handler$dkp000$third_mod$register(Registry.java:1027) ~[?:?] {pl:mixin:APP:second.mixins.json:RegistryMixin from mod second}\n"
                + "\tat TRANSFORMER/first@1.0/a.B.d(B.java:2)\n";
        assertEquals(Map.of(temp.resolve("third-3.jar"), "java.lang.NoSuchMethodError: 'int x.Y.z()'"), FailedStarts.blamedByTrace(merged, jars));
        assertEquals(java.util.Set.of(temp.resolve("first-1.0.jar")),
                FailedStarts.blamedByTrace("java.lang.NoClassDefFoundError: a/B\n\tat TRANSFORMER/first@1.0/a.B.d(B.java:2) ~[?:?] {}\n", jars).keySet());
        // another kind of error, or a mod only on the way to it
        assertEquals(Map.of(), FailedStarts.blamedByTrace("java.lang.NullPointerException: x\n\tat TRANSFORMER/first@1.0/a.B.d(B.java:2)\n", jars));
        assertEquals(Map.of(), FailedStarts.blamedByTrace("java.lang.NoSuchFieldError: x\n\tat TRANSFORMER/minecraft@1.21.1/a.B.d(B.java:2)\n\tat TRANSFORMER/first@1.0/a.B.d(B.java:2)\n", jars));

        Path reports = Files.createDirectories(temp.resolve("crash-reports"));
        Files.writeString(reports.resolve("crash-1-client.txt"), "---- Minecraft Crash Report ----\n\nTime: now\nDescription: Bootstrap\n\n" + merged
                + "\n\nA detailed walkthrough of the error, its code path and all known details is as follows:\n\nMod List: first\n");
        List<String> found = FailedStarts.crashReports(reports, 0);
        assertEquals(1, found.size());
        assertEquals(java.util.Set.of(temp.resolve("third-3.jar")), FailedStarts.blamedByTrace(found.get(0), jars).keySet());
        assertEquals(List.of(), FailedStarts.crashReports(reports, Long.MAX_VALUE));
    }

    @Test
    void aFailedJarStaysOutUntilSomethingChanges(@TempDir Path temp) throws Exception {
        Map<Path, String> jars = jars(temp);
        Path dir = temp.resolve(".legacyconnector"), first = temp.resolve("first-1.0.jar"), third = temp.resolve("third-3.jar");
        new FailedStarts(dir, "b1", "set1").note(List.of(TRANSFORM, ENTRY), jars);
        FailedStarts next = new FailedStarts(dir, "b1", "set1");
        assertNotNull(next.reason(first, "first"));
        assertNotNull(next.reason(third, "third-mod"));
        assertNull(next.reason(temp.resolve("second.jar"), "second"));
        // another set of files may bring the missing class, not the missing list; another build may cure both
        FailedStarts otherSet = new FailedStarts(dir, "b1", "set2");
        assertNotNull(otherSet.reason(first, "first"));
        assertNull(otherSet.reason(third, "third-mod"));
        assertNull(new FailedStarts(dir, "b2", "set1").reason(first, "first"));
        Files.writeString(first, "a new version");
        assertNull(new FailedStarts(dir, "b1", "set1").reason(first, "first"));
    }

    @Test
    void aModThatHasWorkedHereIsNeverLeftOut(@TempDir Path temp) throws Exception {
        Map<Path, String> jars = jars(temp);
        Path dir = temp.resolve(".legacyconnector");
        new FailedStarts(dir, "b1", "s").note(List.of(ENTRY), jars);
        Files.writeString(dir.resolve(FailedStarts.WORKED), "third_mod\n");
        assertNull(new FailedStarts(dir, "b1", "s").reason(temp.resolve("third-3.jar"), "third-mod"));
    }
}
