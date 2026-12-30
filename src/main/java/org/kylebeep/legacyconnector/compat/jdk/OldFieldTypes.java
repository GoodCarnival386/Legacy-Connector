package org.kylebeep.legacyconnector.compat.jdk;

import java.lang.reflect.Field;
import java.util.Set;
import org.kylebeep.legacyconnector.core.LegacyModRecord;

/**
 * The game's number fields that 1.6 gave a wider type (health and damage int to float, speeds float to double). A mod up to 1.5.2 that reads one by reflection casts the
 * boxed value to the type of its own game, so it gets that type; direct reads are converted when the mod is translated, and writes widen by themselves.
 * The names are the shim's, of the fields whose type differs between the field lists of 1.4.7 / 1.5.2 and 1.7.10 (joined by their SRG ids). What the shim has
 * no field for ({@code CombatEntry}, {@code EntityPlayerMP.lastHealth}, {@code EnchantmentHelper$ModifierLiving},
 * {@code EntityAIMoveTowardsRestriction} and {@code EntityAIMoveTowardsTarget}) is not among them.
 */
public final class OldFieldTypes {
    private OldFieldTypes() {}

    private static final String GAME = "legacyconnector.v1_7_10.net.minecraft.";

    /** int up to 1.5.2, float from 1.6. */
    static final Set<String> INTS = Set.of(
            "EntityLivingBase.lastDamage", "EntityLivingBase.prevHealth", "ItemTool.damageVsEntity", "ToolMaterial.damageVsEntity");

    /** float up to 1.5.2, double from 1.6. */
    static final Set<String> FLOATS = Set.of(
            "EntityAIArrowAttack.entityMoveSpeed", "EntityAIAttackOnCollide.speedTowardsTarget", "EntityAIAvoidEntity.farSpeed", "EntityAIAvoidEntity.nearSpeed", "EntityAIFleeSun.movementSpeed",
            "EntityAIFollowOwner.speed", "EntityAIFollowParent.moveSpeed", "EntityAIMate.moveSpeed",
            "EntityAIMoveThroughVillage.movementSpeed", "EntityAIPanic.speed", "EntityAIPlay.field_75261_c", "EntityAITempt.field_75282_b",
            "EntityAIWander.speed", "EntityMoveHelper.speed", "PathNavigate.speed");

    /** The value just read from the field, in the type the reading mod's game had. */
    public static Object asRead(Field field, Object value) {
        if (!(value instanceof Float) && !(value instanceof Double) || !changed(field)) return value;
        LegacyModRecord mod = ReflectionCompat.callerRecord();
        return mod == null ? value : asRead(field, value, mod.version);
    }

    /** @param version the version the reading mod is hosted as (1.0 to 1.3.2 mods as 1.4.7) */
    static Object asRead(Field field, Object value, String version) {
        if (!"1.4.7".equals(version) && !"1.5.2".equals(version) || !field.getDeclaringClass().getName().startsWith(GAME)) return value;
        String name = name(field);
        if (value instanceof Float f && INTS.contains(name)) return f.intValue();
        if (value instanceof Double d && FLOATS.contains(name)) return d.floatValue();
        return value;
    }

    private static boolean changed(Field field) {
        if (!field.getDeclaringClass().getName().startsWith(GAME)) return false;
        String name = name(field);
        return INTS.contains(name) || FLOATS.contains(name);
    }

    private static String name(Field field) {
        return field.getDeclaringClass().getSimpleName() + "." + field.getName();
    }
}
