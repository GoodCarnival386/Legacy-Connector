package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** A mod that puts the content packs in a folder of its own on the class path is translated together with their classes. */
class ContentPackClassesTest {
    @TempDir
    Path game;
    private Path mod;

    private static byte[] type(String name, int fields) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        for (int i = 0; i < fields; i++) w.visitField(Opcodes.ACC_PUBLIC, "f" + i, "I", null, null).visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** {@code new File("/Vehicles/")}, and with {@code adds} the lookup of {@code URLClassLoader.addURL}. */
    private static byte[] modClass(boolean adds) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "cars/CarMod", null, "java/lang/Object", null);
        var a = w.visitAnnotation("Lcpw/mods/fml/common/Mod;", true);
        a.visit("modid", "cars");
        a.visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "packs", "(Lcpw/mods/fml/common/event/FMLPreInitializationEvent;)V", null, null);
        m.visitCode();
        m.visitTypeInsn(Opcodes.NEW, "java/io/File");
        m.visitInsn(Opcodes.DUP);
        m.visitLdcInsn("/Vehicles/");
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/io/File", "<init>", "(Ljava/lang/String;)V", false);
        m.visitInsn(Opcodes.POP);
        if (adds) {
            m.visitLdcInsn(Type.getObjectType("java/net/URLClassLoader"));
            m.visitLdcInsn("addURL");
            m.visitInsn(Opcodes.ACONST_NULL);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Class", "getDeclaredMethod", "(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;", false);
            m.visitInsn(Opcodes.POP);
        }
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static Path zip(Path file, Map<String, byte[]> entries) throws Exception {
        Files.createDirectories(file.getParent());
        try (var out = new ZipOutputStream(Files.newOutputStream(file))) {
            for (var e : entries.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return file;
    }

    @BeforeEach
    void theMod() throws Exception {
        mod = zip(game.resolve("mods/cars.jar"), new LinkedHashMap<>(Map.of("cars/CarMod.class", modClass(true), "cars/model/ModelBase.class", type("cars/model/ModelBase", 0))));
    }

    private List<LegacyJar> merge() throws Exception {
        LegacyJar jar = LegacyJarInspector.inspect(mod);
        assertNotNull(jar);
        List<LegacyJar> list = new ArrayList<>(List.of(jar));
        ContentPackClasses.merge(list, game);
        assertEquals(1, list.size());
        return list;
    }

    @Test
    void thePacksClassesAreInTheModsJar() throws Exception {
        Path a = zip(game.resolve("Vehicles/a.zip"), Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 0), "cars/model/ModelBase.class", type("cars/model/ModelBase", 3), "cars/car.txt", new byte[1]));
        zip(game.resolve("Vehicles/b.zip"), Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 1), "cars/model/ModelBus.class", type("cars/model/ModelBus", 0)));
        byte[] before = Files.readAllBytes(a);
        LegacyJar with = merge().get(0);
        assertTrue(with.path.startsWith(game.resolve(".legacyconnector/contentpacks")), with.path.toString());
        assertEquals("cars.jar", with.fileName());
        assertEquals(mod, with.sourceDir, "the mod sees its own file");
        try (ZipFile zip = new ZipFile(with.path.toFile())) {
            assertArrayEquals(type("cars/model/ModelCar", 0), zip.getInputStream(zip.getEntry("cars/model/ModelCar.class")).readAllBytes(), "the first pack's");
            assertArrayEquals(type("cars/model/ModelBase", 0), zip.getInputStream(zip.getEntry("cars/model/ModelBase.class")).readAllBytes(), "the mod's own");
            assertNotNull(zip.getEntry("cars/model/ModelBus.class"));
            assertNull(zip.getEntry("cars/car.txt"));
        }
        String notes = String.join("\n", with.notes);
        assertTrue(notes.contains("translated with 1 classes of its content pack Vehicles/a.zip"), notes);
        assertTrue(notes.contains("content pack Vehicles/b.zip: 1 classes are in an earlier pack too"), notes);
        assertArrayEquals(before, Files.readAllBytes(a));
        assertTrue(LoaderFlags.CONTENT_PACKS.get("").contains(a.toAbsolutePath().normalize().toString()));
    }

    /** The translation cache goes by the merged jar's bytes. */
    @Test
    void onlyAChangedClassChangesTheJar() throws Exception {
        Path pack = game.resolve("Vehicles/a.zip");
        zip(pack, Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 0), "cars/car.txt", new byte[1]));
        byte[] first = Files.readAllBytes(merge().get(0).path);
        zip(pack, Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 0), "cars/car.txt", new byte[7]));
        assertArrayEquals(first, Files.readAllBytes(merge().get(0).path));
        zip(pack, Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 2)));
        assertTrue(!java.util.Arrays.equals(first, Files.readAllBytes(merge().get(0).path)));
        Files.delete(pack);
        assertEquals(mod, merge().get(0).path);
        assertEquals("", LoaderFlags.CONTENT_PACKS.get(""));
    }

    /** A kept translation is found by name: a pack that comes, changes its classes or goes leads to another one, and back to the first when it is as before. */
    @Test
    void aPackThatComesOrGoesNamesAnotherTranslation() throws Exception {
        byte[] launch = {1, 2, 3};
        String alone = LegacyModLocator.sharedKey(merge().get(0), launch);
        Path pack = game.resolve("Vehicles/a.zip");
        zip(pack, Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 0), "cars/car.txt", new byte[1]));
        String with = LegacyModLocator.sharedKey(merge().get(0), launch);
        assertNotEquals(alone, with);
        zip(pack, Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 0), "cars/car.txt", new byte[7]));
        assertEquals(with, LegacyModLocator.sharedKey(merge().get(0), launch), "no class of the pack changed");
        zip(pack, Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 2)));
        String changed = LegacyModLocator.sharedKey(merge().get(0), launch);
        assertNotEquals(with, changed);
        assertNotEquals(alone, changed);
        Files.delete(pack);
        assertEquals(alone, LegacyModLocator.sharedKey(merge().get(0), launch));
    }

    @Test
    void aDamagedPackCostsOnlyItself() throws Exception {
        Files.createDirectories(game.resolve("Vehicles"));
        Files.write(game.resolve("Vehicles/0broken.zip"), new byte[] {'P', 'K', 3, 4, 9, 9});
        zip(game.resolve("Vehicles/a.zip"), Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 0), "cars/model/ModelBad.class", new byte[] {1, 2, 3},
                "cars/PackMod.class", modClass(false)));
        LegacyJar with = merge().get(0);
        try (ZipFile zip = new ZipFile(with.path.toFile())) {
            assertNotNull(zip.getEntry("cars/model/ModelCar.class"));
            assertNull(zip.getEntry("cars/model/ModelBad.class"));
            assertNull(zip.getEntry("cars/PackMod.class"), "a class under another name than its path");
        }
        String notes = String.join("\n", with.notes);
        assertTrue(notes.contains("content pack Vehicles/0broken.zip could not be read"), notes);
        assertTrue(notes.contains("content pack Vehicles/a.zip: 2 classes cannot be used"), notes);
    }

    @Test
    void aModThatOnlyReadsTheFolderIsLeftAlone() throws Exception {
        zip(mod, Map.of("cars/CarMod.class", modClass(false)));
        zip(game.resolve("Vehicles/a.zip"), Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 0)));
        LegacyJar jar = LegacyJarInspector.inspect(mod);
        List<LegacyJar> list = new ArrayList<>(List.of(jar));
        ContentPackClasses.merge(list, game);
        assertSame(jar, list.get(0));
    }

    @Test
    void anotherFoldersArchivesAreNotTaken() throws Exception {
        zip(game.resolve("Backups/a.zip"), Map.of("cars/model/ModelCar.class", type("cars/model/ModelCar", 0)));
        assertEquals(mod, merge().get(0).path);
    }

    @Test
    void theModItselfIsNoModernModThatSharesItsPackages() throws Exception {
        zip(game.resolve("Vehicles/Pack.zip"), Map.of("cars/model/ModelVan.class", type("cars/model/ModelVan", 1)));
        List<LegacyJar> list = merge();
        assertTrue(!mod.equals(list.get(0).path), "the pack's class is merged in");
        assertEquals(java.util.Set.of(), LegacyModLocator.crossVersionPackages(list, list, List.of(game.resolve("mods"))).modernClashes());
    }
}
