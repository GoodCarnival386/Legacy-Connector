package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.objectweb.asm.Type;

/** The answers are those of the old interfaces' bytecode; every {@code @default} row names a helper of its descriptor. */
class InterfaceDefaults1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theAnswersOfTheOldDefaults() {
        assertTrue(InterfaceDefaults1201.isShearable(null, null, null, null));
        assertTrue(InterfaceDefaults1201.onSheared(null, null, null, null, null, 0).isEmpty());
        var filled = InterfaceDefaults1201.onShearedOld(null, null, null, null, 0);
        filled.add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
        assertEquals(1, filled.size());
        assertEquals("item.armor.equip_generic", InterfaceDefaults1201.equipSound(null).getLocation().getPath());
        var suck = InterfaceDefaults1201.suckShape(null).bounds();
        assertEquals(new net.minecraft.world.phys.AABB(0, 11 / 16.0, 0, 1, 2, 1), suck);
        assertSame(HopperShapes1201.suck(), InterfaceDefaults1201.suckShape(null));
    }

    @Test
    void everyRowNamesAHelper() throws Exception {
        int rows = 0;
        for (String version : new String[] {"1.14.4", "1.15.2", "1.17.1", "1.18.1", "1.18.2", "1.20.1"}) {
            for (String line : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/" + version + "/mc-calls.tsv"))) {
                String[] f = line.split("\t", -1);
                if (line.startsWith("#") || f.length < 6 || !f[2].endsWith("@default")) continue;
                rows++;
                assertTrue(Arrays.stream(Class.forName(f[3].replace('/', '.'), false, getClass().getClassLoader()).getDeclaredMethods())
                        .anyMatch(m -> m.getName().equals(f[4]) && Type.getMethodDescriptor(m).equals(f[5])), line);
            }
        }
        assertEquals(15, rows);
    }
}
