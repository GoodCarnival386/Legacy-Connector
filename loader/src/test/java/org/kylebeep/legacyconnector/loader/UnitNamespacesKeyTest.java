package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.resource.UnitNamespaces1122;
import org.kylebeep.legacyconnector.loader.transform.CrossVersionPackages;
import org.kylebeep.legacyconnector.loader.transform.ModernLibraries;

/**
 * The files of a translated 1.12.2 jar, and of its add-ons, depend on which 1.12.2 mods have a namespace of their own
 * ({@link UnitNamespaces1122#describe}). That follows from the side-by-side plan, and the plan is in every version's part of the cache key: the same
 * jars with another plan (the config switched it off) are translated again.
 */
class UnitNamespacesKeyTest {
    @TempDir
    Path dir;

    @AfterEach
    void noPlan() {
        SideBySide.setCurrent(SideBySide.NONE);
        NativeLibraries1201.setIsolated(Set.of());
        LoaderFlags.UNIT_NAMESPACES_1122.set("");
    }

    private LegacyJar jar(LegacyVersion version, String id) throws IOException {
        Path p = dir.resolve(id + "-" + version.id() + ".jar");
        Files.write(p, (id + version.id()).getBytes(StandardCharsets.UTF_8));
        LegacyJar j = new LegacyJar(p);
        j.version = version;
        LegacyModDecl m = new LegacyModDecl();
        m.legacyId = id;
        m.mainClass = "org/example/Main";
        j.mods.add(m);
        return j;
    }

    private static String key(LegacyJar of, List<LegacyJar> all) throws IOException {
        Map<LegacyVersion, byte[]> set = LegacyModLocator.modSetDigests(all, List.of(), CrossVersionPackages.NONE, Map.of(), ModernLibraries.NONE, "");
        return LegacyModLocator.sharedKey(of, set.get(of.version));
    }

    @Test
    void thePairsAreInTheKeyOfTheModAndOfItsAddOns() throws IOException {
        LegacyJar old = jar(LegacyVersion.V1_12_2, "magic"), addon = jar(LegacyVersion.V1_12_2, "magicaddon"), newer = jar(LegacyVersion.V1_20_1, "magic");
        List<LegacyJar> all = List.of(old, addon, newer);
        SideBySide.setCurrent(SideBySide.NONE);
        String oldKey = key(old, all), addonKey = key(addon, all);
        assertEquals("", UnitNamespaces1122.describe(all));

        var unit = new SideBySide.Unit(LegacyVersion.V1_12_2, "magic", SideBySide.newIdFor("magic", LegacyVersion.V1_12_2), Set.of(), "the 1.20.1 copy has the same mod id");
        SideBySide.setCurrent(SideBySidePlanner.plan(all, Set.of(), new Properties(), List.of(unit)).plan());
        String pairs = UnitNamespaces1122.describe(all);
        assertEquals("magic=magic_l1122", pairs);
        for (String pair : pairs.split(",")) assertTrue(SideBySide.current().fingerprint().contains("1.12.2:" + pair + "="), "every pair is in the plan's fingerprint");
        assertNotEquals(oldKey, key(old, all));
        assertNotEquals(addonKey, key(addon, all));

        Properties off = new Properties();
        off.setProperty("experimental.sideBySideLibraries", "false");
        old.mods.get(0).namespaceOverride = null;
        SideBySide.setCurrent(SideBySidePlanner.plan(all, Set.of(), off, List.of(unit)).plan());
        assertEquals("", UnitNamespaces1122.describe(all));
        assertEquals(oldKey, key(old, all), "without a pair the key is what it was");
        assertEquals(addonKey, key(addon, all));
    }

    /** A translation that is kept for other mod sets has these parts in its name: an add-on's files are renamed by the pairs, whatever the plan's text says. */
    @Test
    void thePairsAreInTheNameOfATranslationKeptPerJar() {
        String without = LegacyModLocator.launchParts(CrossVersionPackages.NONE);
        LoaderFlags.UNIT_NAMESPACES_1122.set("magic=magic_l1122");
        assertNotEquals(without, LegacyModLocator.launchParts(CrossVersionPackages.NONE));
        LoaderFlags.UNIT_NAMESPACES_1122.set("");
        assertEquals(without, LegacyModLocator.launchParts(CrossVersionPackages.NONE));
    }
}
