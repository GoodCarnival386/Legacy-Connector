package org.kylebeep.legacyconnector.compat.terrablender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import terrablender.api.RegionType;
import terrablender.api.SurfaceRuleManager.RuleCategory;

/** A region type a mod adds to TerraBlender's enum starts the server and gets the mod's surface rules, as with TerraBlender 3 (#768). */
class RegionTypesTest {
    /** What a mod's mixin adds to the enum: a constant past the ones TerraBlender has. */
    private static <E extends Enum<E>> E constant(Class<E> type, String name, int ordinal) throws Exception {
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) field.get(null);
        E made = type.cast(unsafe.allocateInstance(type));
        unsafe.putObject(made, unsafe.objectFieldOffset(Enum.class.getDeclaredField("name")), name);
        unsafe.putInt(made, unsafe.objectFieldOffset(Enum.class.getDeclaredField("ordinal")), ordinal);
        return made;
    }

    @Test
    void anAddedTypePassesAsTheOverworld() throws Exception {
        RegionType added = constant(RegionType.class, "MOONS", RegionType.values().length);
        assertTrue(RegionTypes.added(added));
        assertEquals(RegionType.OVERWORLD.ordinal(), RegionTypes.knownOrdinal(added));
        for (RegionType own : RegionType.values()) {
            assertFalse(RegionTypes.added(own), own.name());
            assertEquals(own.ordinal(), RegionTypes.knownOrdinal(own));
        }
        assertFalse(RegionTypes.added(null));
    }

    @Test
    void theCategoryIsTheOneOfTheSameNameElseTheChosenOne() throws Exception {
        RegionType added = constant(RegionType.class, "MOONS", 2);
        assertSame(RuleCategory.OVERWORLD, RegionTypes.category(added, RuleCategory.OVERWORLD), "a mod without a category of its own");
        assertSame(RuleCategory.NETHER, RegionTypes.category(RegionType.NETHER, RuleCategory.NETHER));
        assertSame(RuleCategory.END, RegionTypes.category(null, RuleCategory.END));
    }

    public static final class SettingsOfAnOldMixin {
        RegionType told;

        public void setRegionType(RegionType type) {
            told = type;
        }
    }

    @Test
    void anOldMixinsSettingsAreToldTheType() {
        SettingsOfAnOldMixin settings = new SettingsOfAnOldMixin();
        RegionTypes.tell(settings, RegionType.NETHER);
        assertSame(RegionType.NETHER, settings.told);
        RegionTypes.tell(settings, null);
        assertSame(RegionType.NETHER, settings.told);
        RegionTypes.tell(new Object(), RegionType.NETHER); // no such mod: nothing to tell
    }

    /** The calls the mixins wrap are where they are expected; a new version of the target that moves them shows here. */
    @Test
    void theWrappedCallsExist() throws Exception {
        assertEquals(1, calls("terrablender/util/LevelUtils", "initializeBiomes", "terrablender/api/RegionType", "ordinal"));
        assertEquals(2, calls("terrablender/util/LevelUtils", "initializeBiomes", "terrablender/worldgen/IExtendedNoiseGeneratorSettings", "setRuleCategory"));
        assertEquals(1, calls("net/minecraft/client/Minecraft", "doWorldLoad", "java/lang/Thread", "yield"));
    }

    private static int calls(String owner, String method, String calledOwner, String called) throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = RegionTypesTest.class.getClassLoader().getResourceAsStream(owner + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        int found = 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals(method)) continue;
            for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c && c.owner.equals(calledOwner) && c.name.equals(called)) found++;
        }
        return found;
    }
}
