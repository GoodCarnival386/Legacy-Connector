package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnTweaker1710;

/** The run time's side of 1.7.10 mods' mixins and tweakers. */
class Mixins1710RunTimeTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** The loader decides by the index whether a mixin's handler runs at a place: a key it does not see would have the handler applied elsewhere or reported lost. */
    @Test
    void theIndexNamesEveryPlace() throws Exception {
        Set<String> index;
        try (var in = CoremodSites.class.getClassLoader().getResourceAsStream("legacyconnector/shim-index.txt")) {
            index = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().filter(l -> l.startsWith("H ")).map(l -> l.substring(2)).collect(Collectors.toSet());
        }
        assertTrue(index.size() > 200, "places in the index: " + index.size());
        Path folder = Path.of(CoremodSites.class.getProtectionDomain().getCodeSource().getLocation().toURI()).resolve(CoremodSites.class.getPackageName().replace('.', '/'));
        int loaded = 0;
        try (var files = Files.list(folder)) {
            for (Path f : files.toList()) {
                String name = f.getFileName().toString();
                if (!name.matches("CoremodSites\\w*\\.class")) continue;
                Class.forName(CoremodSites.class.getPackageName() + "." + name.substring(0, name.length() - 6));
                loaded++;
            }
        }
        assertTrue(loaded > 5, "classes with places: " + loaded);
        var sites = CoremodSites.class.getDeclaredField("SITES");
        var keys = CoremodSites.Site.class.getDeclaredField("keys");
        var label = CoremodSites.Site.class.getDeclaredField("label");
        sites.setAccessible(true);
        keys.setAccessible(true);
        label.setAccessible(true);
        Set<String> missing = new TreeSet<>();
        for (Object site : (List<?>) sites.get(null)) {
            if (String.valueOf(label.get(site)).contains("1.12.2")) continue;
            for (String key : (String[]) keys.get(site)) {
                String plain = key.startsWith("=") ? key.substring(1) : key;
                if (plain.contains("#swapped:") || !plain.startsWith("net/minecraft")) continue;
                if (!index.contains(plain)) missing.add(plain);
            }
        }
        assertEquals(Set.of(), missing);
    }

    @Test
    void theManifestsTweakersRunInTheirOrderAndAFailingOneIsLeft(@TempDir Path dir) throws Exception {
        URL[] jars = new URL[2];
        String[] lists = {OwnTweaker1710.Second.class.getName() + "\n5", OwnTweaker1710.class.getName() + "\n-1"};
        for (int i = 0; i < 2; i++) {
            Path list = dir.resolve("mod" + i + "/META-INF/legacyconnector-tweaker.txt");
            Files.createDirectories(list.getParent());
            Files.writeString(list, lists[i]);
            jars[i] = dir.resolve("mod" + i).toUri().toURL();
        }
        OwnTweaker1710.CALLS.clear();
        try (var loader = new URLClassLoader(jars, getClass().getClassLoader())) {
            CoreModPlugins.runTweakers(loader, new File("game"));
        }
        assertEquals(List.of("options game", "loader", "second"), OwnTweaker1710.CALLS);
    }

    @Test
    void aFailedHandlerIsRemembered() {
        assertFalse(MixinFaults.failed("Some.handler"));
        MixinFaults.told(new NullPointerException("nothing there"), "Some.handler");
        MixinFaults.told(new NullPointerException("nothing there"), "Some.handler");
        assertTrue(MixinFaults.failed("Some.handler"));
    }
}
