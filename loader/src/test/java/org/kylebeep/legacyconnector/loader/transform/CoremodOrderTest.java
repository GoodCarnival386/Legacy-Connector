package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyModDecl;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Legacy coremods see the classes of a mod set in one order: dependencies first, superclasses first, however the jars were listed. */
class CoremodOrderTest {
    private static LegacyJar jar(String file, String id, String dependencies) {
        LegacyJar jar = new LegacyJar(Path.of(file));
        jar.version = LegacyVersion.V1_7_10;
        LegacyModDecl mod = new LegacyModDecl();
        mod.legacyId = id;
        mod.dependencies = dependencies;
        jar.mods.add(mod);
        return jar;
    }

    private static byte[] cls(String name, String superName) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, superName, null);
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void aModComesAfterTheModsItNeeds() {
        LegacyJar addon = jar("a-addon.jar", "Addon", "required-after:Library;after:Absent");
        LegacyJar early = jar("z-early.jar", "Early", "before:Addon");
        LegacyJar library = jar("m-library.jar", "library", "");
        LegacyJar other = jar("B-other.jar", "Other", "");
        List<LegacyJar> expected = List.of(library, early, addon, other);
        assertEquals(expected, CoremodOrder.jars(List.of(addon, early, library, other)));
        assertEquals(expected, CoremodOrder.jars(List.of(other, library, early, addon)), "the order they are listed in does not matter");
    }

    @Test
    void modsThatNeedEachOtherKeepOneOrder() {
        LegacyJar a = jar("a.jar", "A", "after:B");
        LegacyJar b = jar("b.jar", "B", "after:A");
        assertEquals(List.of(b, a), CoremodOrder.jars(List.of(a, b)));
        assertEquals(List.of(b, a), CoremodOrder.jars(List.of(b, a)));
    }

    @Test
    void aSuperclassComesBeforeItsSubclasses() {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("m/Leaf", cls("m/Leaf", "m/Middle"));
        classes.put("m/Alone", cls("m/Alone", "java/lang/Object"));
        classes.put("m/Middle", cls("m/Middle", "m/Root"));
        classes.put("m/Broken", new byte[] {1, 2, 3});
        classes.put("m/Root", cls("m/Root", "net/minecraft/block/Block"));
        classes.put("m/Circle", cls("m/Circle", "m/Circle"));
        assertEquals(List.of("m/Root", "m/Middle", "m/Leaf", "m/Alone", "m/Broken", "m/Circle"), CoremodOrder.classes(classes));
    }
}
