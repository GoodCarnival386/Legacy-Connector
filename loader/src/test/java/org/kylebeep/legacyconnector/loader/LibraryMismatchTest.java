package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The message about a mod whose library is installed as a 1.21.1 build that lacks much of what the mod uses. */
class LibraryMismatchTest {
    @TempDir
    Path dir;

    private static String missing(String... classes) {
        StringBuilder sb = new StringBuilder();
        for (String c : classes) sb.append("  note: Soft link: class ").append(c).append(" does not exist in 1.21.1; stand-in throws when used\n");
        return sb.toString();
    }

    private static final String BROKEN = missing("vazkii.patchouli.client.book.Page", "vazkii.patchouli.common.A", "vazkii.patchouli.network.B", "vazkii.patchouli.util.C")
            + "  note: Soft link: method vazkii.patchouli.common.D.<init>(Ljava.lang.String;)V does not exist in 1.21.1; stand-in does nothing\n";

    private Path jar(String name, String toml, String text, String... classes) throws Exception {
        Path p = dir.resolve(name);
        try (var z = new ZipOutputStream(Files.newOutputStream(p))) {
            z.putNextEntry(new ZipEntry(toml));
            z.write(text.getBytes(StandardCharsets.UTF_8));
            for (String c : classes) z.putNextEntry(new ZipEntry(c + ".class"));
        }
        return p;
    }

    private LegacyJar old(String name, String id, String display, String dependency) throws Exception {
        LegacyJar j = new LegacyJar(jar(name, "META-INF/mods.toml", "modLoader=\"javafml\"\nloaderVersion=\"[47,)\"\n[[mods]]\nmodId=\"" + id + "\"\n" + dependency, "some/" + id + "/Main"));
        j.version = LegacyVersion.V1_20_1;
        LegacyModDecl m = new LegacyModDecl();
        m.legacyId = id;
        m.name = display;
        j.mods.add(m);
        return j;
    }

    private static String dependency(boolean mandatory) {
        return "[[dependencies.oldmod]]\nmodId=\"patchouli\"\nmandatory=" + mandatory + "\nversionRange=\"[84,)\"\n";
    }

    private Path library() throws Exception {
        return jar("patchouli-native.jar", "META-INF/neoforge.mods.toml", "modLoader=\"javafml\"\nloaderVersion=\"[4,)\"\n[[mods]]\nmodId=\"patchouli\"\nversion=\"93\"\n",
                "vazkii/patchouli/common/Kept");
    }

    @Test
    void aMissingCoreIsToldWithBothVersions() throws Exception {
        LegacyJar mod = old("oldmod.jar", "oldmod", "Old Mod", dependency(true));
        var f = LibraryMismatch.judge(mod, BROKEN, List.of(mod), LibraryMismatch.nativeMods(List.of(library())));
        assertEquals(1, f.size());
        String text = LibraryMismatch.message(f);
        assertTrue(text.contains("Old Mod (for Minecraft 1.20.1) needs Patchouli for Minecraft 1.20.1 (84 or newer). Installed is Patchouli 93 for 1.21.1, "
                + "which lacks 3 classes and 1 methods"), text);
        assertTrue(text.contains("Remove it and put Patchouli for Minecraft 1.20.1 (84 or newer) into the mods folder instead."), text);
        assertFalse(text.contains("cannot run together"), text);
    }

    @Test
    void withBothVersionsInstalledTheUsedOneIsNamedAndWhoNeedsIt() throws Exception {
        LegacyJar mod = old("oldmod.jar", "oldmod", "Old Mod", dependency(true)), copy = old("Patchouli-1.20.1-84.jar", "patchouli", "Patchouli", "");
        Path user = jar("user.jar", "META-INF/neoforge.mods.toml", "modLoader=\"javafml\"\nloaderVersion=\"[4,)\"\n[[mods]]\nmodId=\"newmod\"\nversion=\"1\"\n"
                + "[[dependencies.newmod]]\nmodId=\"patchouli\"\ntype=\"required\"\n");
        String text = LibraryMismatch.message(LibraryMismatch.judge(mod, BROKEN, List.of(mod, copy), LibraryMismatch.nativeMods(List.of(library(), user))));
        assertTrue(text.contains("the one for 1.21.1 is used: remove it, and Patchouli-1.20.1-84.jar is used instead."), text);
        assertTrue(text.contains("these mods need the one for 1.21.1: newmod"), text);
    }

    /** An add-on of a content mod that is in no table of libraries, beside that mod's 1.21.1 build (#768). */
    @Test
    void anAddOnOfAContentModIsToldToo() throws Exception {
        LegacyJar mod = old("addon.jar", "oldmod", "Old Add-on", "[[dependencies.oldmod]]\nmodId=\"skyland\"\nmandatory=true\nversionRange=\"[1.20.1,]\"\n");
        Path base = jar("skyland.jar", "META-INF/neoforge.mods.toml", "modLoader=\"javafml\"\nloaderVersion=\"[4,)\"\n[[mods]]\nmodId=\"skyland\"\nversion=\"1.5\"\n"
                + "displayName=\"The Skyland\"\n", "com/skyland/block/Kept");
        String report = missing("com.skyland.api.Types", "com.skyland.item.KeyItem", "com.skyland.network.Handler");
        String text = LibraryMismatch.message(LibraryMismatch.judge(mod, report, List.of(mod), LibraryMismatch.nativeMods(List.of(base))));
        assertTrue(text.contains("Old Add-on (for Minecraft 1.20.1) needs The Skyland for Minecraft 1.20.1 (1.20.1 or newer). Installed is The Skyland 1.5 for 1.21.1, "
                + "which lacks 3 classes and 0 methods"), text);
    }

    @Test
    void anUnimportantMissSaysNothing() throws Exception {
        LegacyJar mod = old("oldmod.jar", "oldmod", "Old Mod", dependency(true)), optional = old("opt.jar", "oldmod", "Old Mod", dependency(false));
        var natives = LibraryMismatch.nativeMods(List.of(library()));
        String screens = missing("vazkii.patchouli.client.A", "vazkii.patchouli.gui.B", "vazkii.patchouli.jei.C", "vazkii.patchouli.client.D", "vazkii.patchouli.common.E");
        assertEquals(List.of(), LibraryMismatch.judge(mod, screens, List.of(mod), natives), "screens and plugins, one class of the core");
        assertEquals(List.of(), LibraryMismatch.judge(mod, missing("other.lib.A", "other.lib.B", "other.lib.C"), List.of(mod), natives), "another mod's classes");
        assertEquals(List.of(), LibraryMismatch.judge(optional, BROKEN, List.of(optional), natives), "an optional dependency");
        assertEquals(List.of(), LibraryMismatch.judge(mod, BROKEN, List.of(mod), java.util.Map.of()), "no native build installed");
        assertNull(LibraryMismatch.message(new ArrayList<>()));
        assertArrayEquals(new int[] {3, 1}, LibraryMismatch.coreMisses(BROKEN, c -> c.startsWith("vazkii/patchouli/")));
    }

    @Test
    void leftOutModsAreNamedWithTheReason() {
        assertNull(LibraryMismatch.leftOut(java.util.Map.of()));
        String one = LibraryMismatch.leftOut(java.util.Map.of("addon.jar", "not loaded: it needs X"));
        assertTrue(one.startsWith("Legacy Connector: a mod was left out.\n- addon.jar: it needs X\n"), one);
        var many = new java.util.HashMap<String, String>();
        for (int i = 10; i < 23; i++) many.put("m" + i + ".jar", "why");
        String text = LibraryMismatch.leftOut(many);
        assertTrue(text.contains("13 mods were left out") && text.contains("- m19.jar: why") && !text.contains("m20.jar") && text.contains("- 3 more"), text);
    }

    @Test
    void versionRangesInWords() {
        assertEquals("1.11.113 or newer", LibraryMismatch.wanted("[1.11.113,)"));
        assertEquals("1.2", LibraryMismatch.wanted("[1.2]"));
        assertEquals("1 or newer, older than 2", LibraryMismatch.wanted("[1,2)"));
        assertEquals("1 to 2", LibraryMismatch.wanted("[1,2]"));
        assertEquals("older than 2", LibraryMismatch.wanted("(,2)"));
        assertEquals("", LibraryMismatch.wanted("*"));
        assertEquals("", LibraryMismatch.wanted("${lib_range}"));
    }
}
