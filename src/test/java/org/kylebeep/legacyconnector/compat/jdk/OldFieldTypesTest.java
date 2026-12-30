package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityMoveHelper;
import org.junit.jupiter.api.Test;

/** EntityLiving.lastDamage was an int up to 1.5.2 (1.2.5: acq.cc), a float from 1.6: SDK's Mods casts the value it reads by name to Integer. */
class OldFieldTypesTest {
    static class Own {
        float lastDamage;
    }

    private static Field field(Class<?> owner, String name) throws Exception {
        return owner.getDeclaredField(name);
    }

    @Test
    void anOldModReadsTheTypeOfItsOwnGame() throws Exception {
        Field damage = field(EntityLivingBase.class, "lastDamage"), speed = field(EntityMoveHelper.class, "speed");
        for (String version : new String[] {"1.4.7", "1.5.2"}) {
            assertEquals(Integer.valueOf(3), OldFieldTypes.asRead(damage, 3.5F, version));
            assertEquals(Float.valueOf(0.25F), OldFieldTypes.asRead(speed, 0.25D, version));
        }
    }

    /** A key that names no field of the shim, or one of another type, would never be asked for. */
    @Test
    void everyKeyNamesAFieldOfTheWiderType() throws Exception {
        for (String key : OldFieldTypes.INTS) assertSame(float.class, shimField(key).getType(), key);
        for (String key : OldFieldTypes.FLOATS) assertSame(double.class, shimField(key).getType(), key);
    }

    private static Field shimField(String key) throws Exception {
        String owner = key.substring(0, key.indexOf('.')), name = key.substring(key.indexOf('.') + 1);
        for (String place : new String[] {"entity.", "entity.ai.", "item.", "item.Item$", "pathfinding."}) {
            try {
                return Class.forName("legacyconnector.v1_7_10.net.minecraft." + place + owner, false, OldFieldTypes.class.getClassLoader()).getDeclaredField(name);
            } catch (ClassNotFoundException elsewhere) {
                // the next package
            }
        }
        throw new AssertionError("no class of the shim: " + key);
    }

    @Test
    void laterModsAndOtherFieldsKeepTheValue() throws Exception {
        Field damage = field(EntityLivingBase.class, "lastDamage");
        for (String version : new String[] {"1.6.4", "1.7.10", null}) assertEquals(3.5F, OldFieldTypes.asRead(damage, 3.5F, version));
        assertEquals(3.5F, OldFieldTypes.asRead(damage, 3.5F), "no mod on the stack");
        assertEquals(3.5F, OldFieldTypes.asRead(field(Own.class, "lastDamage"), 3.5F, "1.4.7"), "a mod's own field");
        assertEquals(3.5F, OldFieldTypes.asRead(field(EntityLivingBase.class, "limbSwing"), 3.5F, "1.4.7"));
    }
}
