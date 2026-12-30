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

    @Test
    void laterModsAndOtherFieldsKeepTheValue() throws Exception {
        Field damage = field(EntityLivingBase.class, "lastDamage");
        for (String version : new String[] {"1.6.4", "1.7.10", null}) assertEquals(3.5F, OldFieldTypes.asRead(damage, 3.5F, version));
        assertEquals(3.5F, OldFieldTypes.asRead(damage, 3.5F), "no mod on the stack");
        assertEquals(3.5F, OldFieldTypes.asRead(field(Own.class, "lastDamage"), 3.5F, "1.4.7"), "a mod's own field");
        assertEquals(3.5F, OldFieldTypes.asRead(field(EntityLivingBase.class, "limbSwing"), 3.5F, "1.4.7"));
    }
}
