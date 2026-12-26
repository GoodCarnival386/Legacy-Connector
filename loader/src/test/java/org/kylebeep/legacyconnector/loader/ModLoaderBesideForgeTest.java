package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Up to 1.6.4 a jar could hold {@code @Mod} classes and ModLoader's {@code mod_*} classes side by side, and FML loaded both. */
class ModLoaderBesideForgeTest {
    private static byte[] type(String name, String parent, String modId, String accepted) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, parent, null);
        if (modId != null) {
            var a = cw.visitAnnotation("Lcpw/mods/fml/common/Mod;", true);
            a.visit("modid", modId);
            a.visit("name", modId);
            a.visit("version", "1.0");
            a.visit("acceptedMinecraftVersions", accepted);
            a.visitEnd();
        }
        var init = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, parent, "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(1, 1);
        init.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static LegacyJar jar(Path dir, String minecraft, boolean bothKinds) throws IOException {
        Path jar = dir.resolve("Mixed-" + minecraft + ".jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            // the ModLoader classes come first in the jar on purpose: the @Mod must still be the jar's first mod
            put(zip, "mod_Blocks", type("mod_Blocks", "BaseMod", null, null));
            put(zip, "mod_Castle", type("mod_Castle", "BaseMod", null, null));
            put(zip, "mod_mobs", bothKinds ? type("mod_mobs", "BaseMod", "mobs", "[" + minecraft + "]") : type("mod_mobs", "java/lang/Object", "mobs", "[" + minecraft + "]"));
        }
        return LegacyJarInspector.inspect(jar);
    }

    private static void put(ZipOutputStream zip, String name, byte[] bytes) throws IOException {
        zip.putNextEntry(new ZipEntry(name + ".class"));
        zip.write(bytes);
        zip.closeEntry();
    }

    private static List<String> ids(LegacyJar jar) {
        return jar.mods.stream().map(m -> m.legacyId).toList();
    }

    @Test
    void bothKindsOfModsLoad(@TempDir Path dir) throws IOException {
        for (String mc : List.of("1.6.4", "1.5.2", "1.4.7")) {
            LegacyJar jar = jar(dir, mc, false);
            assertNotNull(jar, mc);
            assertSame(LegacyVersion.fromMinecraftVersion(mc), jar.version, mc);
            assertEquals("mobs", jar.mods.get(0).legacyId, mc);
            assertEquals(List.of("mobs", "mod_Blocks", "mod_Castle"), ids(jar).stream().sorted().toList(), mc);
            assertFalse(jar.mods.get(0).modLoader);
            for (LegacyModDecl mod : jar.mods.subList(1, 3)) {
                assertTrue(mod.modLoader, mod.legacyId);
                assertEquals(mod.legacyId, mod.name);
                assertNotNull(mod.version);
            }
        }
    }

    /** Existing worlds have the ModLoader classes' blocks and items under the {@code @Mod}'s id, the only mod of such a jar that loaded before. */
    @Test
    void theirContentKeepsTheIdOfTheMod(@TempDir Path dir) throws IOException {
        LegacyJar jar = jar(dir, "1.6.4", false);
        var mods = com.google.gson.JsonParser.parseString(new String(org.kylebeep.legacyconnector.loader.meta.ModMetadataGenerator.legacyJson(jar),
                java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("mods");
        assertEquals(3, mods.size());
        for (var e : mods) assertEquals("mobs", e.getAsJsonObject().get("modernId").getAsString());
        assertFalse(mods.get(0).getAsJsonObject().has("contentId"));
        assertEquals("mobs", mods.get(1).getAsJsonObject().get("contentId").getAsString());
        assertEquals("mod_blocks", jar.mods.get(1).fmlId(), "a mod of its own for everything else");
    }

    @Test
    void aClassThatIsBothLoadsOnce(@TempDir Path dir) throws IOException {
        LegacyJar jar = jar(dir, "1.6.4", true);
        assertEquals(List.of("mobs", "mod_Blocks", "mod_Castle"), ids(jar).stream().sorted().toList());
        assertEquals("mobs", jar.mods.get(0).legacyId);
    }

    /** 1.7 dropped ModLoader: a class that is left over in a 1.7.10 jar was never loaded. */
    @Test
    void a1710JarGainsNoMods(@TempDir Path dir) throws IOException {
        LegacyJar jar = jar(dir, "1.7.10", false);
        assertSame(LegacyVersion.V1_7_10, jar.version);
        assertEquals(List.of("mobs"), ids(jar));
    }
}
