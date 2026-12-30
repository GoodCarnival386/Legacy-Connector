package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityMoveHelper;
import org.junit.jupiter.api.Test;

/** EntityLiving.lastDamage was an int up to 1.5.2 (1.2.5: acq.cc), a float from 1.6: SDK's Mods casts the value it reads by name to Integer. */
class OldFieldTypesTest {
    @org.junit.jupiter.api.BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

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

    /** IC2 looks for the field of SoundManager whose type is exactly the sound library's class, and reads it without an object. */
    @Test
    void theTypeAndTheHolderOfTheOldGame() throws Exception {
        Class<?> manager = legacyconnector.v1_7_10.net.minecraft.client.audio.SoundManager.class;
        Field system = field(manager, "sndSystem");
        for (String version : new String[] {"1.4.7", "1.5.2"}) {
            assertSame(legacyconnector.v1_7_10.paulscode.sound.SoundSystem.class, OldFieldTypes.typeAs(system, system.getType(), version));
        }
        assertSame(system.getType(), OldFieldTypes.typeAs(system, system.getType(), "1.7.10"));
        assertSame(int.class, OldFieldTypes.typeAs(field(EntityLivingBase.class, "lastDamage"), float.class, "1.4.7"));
        assertSame(float.class, OldFieldTypes.typeAs(field(EntityLivingBase.class, "lastDamage"), float.class, "1.6.4"));
        assertTrue(LegacyFieldOrder.wasStatic(manager, "sndSystem", "1.2.5"));
        assertTrue(LegacyFieldOrder.wasStatic(manager, "loaded", "1.4.7"));
        assertFalse(LegacyFieldOrder.wasStatic(manager, "options", "1.4.7"));
        assertSame(system.getType(), ReflectionCompat.getType(system), "no mod on the stack");
    }

    /** WorldInfo.theGameType: NEI 1.0.5 writes the mode's number into it. */
    @Test
    void theGameModeIsWrittenByNumber() throws Exception {
        var info = new legacyconnector.v1_7_10.net.minecraft.world.storage.WorldInfo(new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound());
        Field mode = ReflectionCompat.getDeclaredField(info.getClass(), "theGameType");
        assertEquals("theGameType", ReflectionCompat.getName(mode));
        ReflectionCompat.setInt(mode, info, 1);
        assertSame(legacyconnector.v1_7_10.net.minecraft.world.WorldSettings.GameType.CREATIVE, info.getGameType());
        assertSame(info.getGameType(), ReflectionCompat.get(mode, info));
    }

    /** A field Forge added was never obfuscated: 1.2.5's table has it under its own name, so the place holds the shim's field. */
    @Test
    void forgesFieldsKeepTheirNames() {
        Field[] fields = LegacyFieldOrder.declaredFieldsAs(legacyconnector.v1_7_10.net.minecraft.item.crafting.FurnaceRecipes.class, "1.2.5");
        assertEquals("metaSmeltingList", fields[2].getName());
    }
}
