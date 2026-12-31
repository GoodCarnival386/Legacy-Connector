package org.kylebeep.legacyconnector.mixinplugin.late;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The names of registry entries in saved data while mods of 1.20.1 are hosted: read and written as that version did. Its codec read an unknown name as the
 * registry's default (air) and refused to write a value that was never registered, so that a mod did not save air over what it had.
 */
class RegistryLegacyNamesMixinTest {
    @Test
    void anUnregisteredValueIsAnErrorAndNeverTheDefault(@TempDir Path dir) throws Exception {
        String target = "net.minecraft.core.Registry";
        Path own = Files.createDirectory(dir.resolve("mixin")), root = dir.resolve("game"), type = root.resolve(target.replace('.', '/') + ".class");
        PutBackHooks1165MixinTest.applied(own, "RegistryLegacyNamesMixin", target);
        Files.createDirectories(type.getParent());
        Files.copy(own.resolve("out.class"), type);

        Path out = dir.resolve("lines.txt"), log = dir.resolve("lines.log"), argFile = dir.resolve("lines.args");
        String cp = (root + File.pathSeparator + System.getProperty("java.class.path")).replace('\\', '/');
        Files.writeString(argFile, "-Xmx1g\n-Dlegacyconnector.forge1201.mods=example\n-cp\n\"" + cp + "\"\n");
        Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + argFile, RegistryLegacyNamesRun.class.getName(),
                out.toString()).directory(dir.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!p.waitFor(240, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            throw new AssertionError("timed out: " + Files.readString(log));
        }
        assertEquals(0, p.exitValue(), Files.readString(log));
        assertEquals(String.join("\n", List.of(
                "hosted: true",
                "defaulted: minecraft:block true minecraft:item true minecraft:fluid true minecraft:entity_type true",
                "unregistered written as an entry: none",
                "registered not itself again: none",
                "unknown name not the default: none",
                "item never registered: error, with a tag error, with a component error",
                "what the mod had saved: 5 minecraft:apple",
                "registered: {Count:5,id:\"minecraft:apple\"}",
                "renamed: 3 minecraft:short_grass written minecraft:short_grass",
                "empty: {Count:0,id:\"minecraft:air\"}",
                "a list with an unknown item: 1 minecraft:apple, none, 2 minecraft:stick")), String.join("\n", Files.readAllLines(out)), Files.readString(log));
    }
}
