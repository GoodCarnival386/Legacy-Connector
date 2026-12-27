package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The offline tools (the gap reports behind the compatibility probe) run {@link LegacyJarInspector} without NeoForge's mod loader on the class path, so
 * inspecting a jar must load no class that needs it ({@code LegacyModLocator} does: it implements the loader's service interfaces).
 */
class InspectorWithoutModLoaderTest {
    @TempDir
    Path dir;

    @Test
    void inspectsAJarInAVersionFolder() throws Exception {
        Path jar = dir.resolve("mods/1.20.1/example.jar");
        Files.createDirectories(jar.getParent());
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
            out.write(("modLoader=\"javafml\"\nloaderVersion=\"[47,)\"\nlicense=\"MIT\"\n[[mods]]\nmodId=\"examplemod\"\nversion=\"1.0\"\n"
                    + "[[dependencies.examplemod]]\nmodId=\"minecraft\"\nmandatory=true\nversionRange=\"[1.20.1,1.21)\"\n").getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
        List<URL> path = new ArrayList<>();
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            String name = new File(entry).getName();
            // NeoForge's loader and the libraries only it brings
            if (name.startsWith("loader-4") || name.startsWith("earlydisplay") || name.startsWith("securejarhandler") || name.startsWith("modlauncher")) continue;
            path.add(new File(entry).toURI().toURL());
        }
        try (URLClassLoader bare = new URLClassLoader(path.toArray(URL[]::new), ClassLoader.getPlatformClassLoader())) {
            assertThrows(ClassNotFoundException.class, () -> bare.loadClass("net.neoforged.neoforgespi.locating.IModFileCandidateLocator"));
            var inspect = bare.loadClass(LegacyJarInspector.class.getName()).getMethod("inspect", Path.class);
            assertNotNull(inspect.invoke(null, jar));
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw new IOException("inspecting needs a class the offline tools do not have", e.getCause());
        }
    }
}
