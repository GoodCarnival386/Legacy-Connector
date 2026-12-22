package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MiddleCompat;

/**
 * Entities of Minecraft 1.15.2 on 1.21.1 ({@code forward/1.15.2/mc-calls.tsv}). 1.15 built an entity's attribute map while the entity was constructed:
 * {@code LivingEntity}'s constructor called the overridable {@code registerAttributes()}, where a mod registered its attributes
 * ({@code getAttributes().registerAttribute(ATTACK_DAMAGE)}) and set base values. 1.16 moved the attributes into a per-type supplier made before any
 * entity exists; an attribute the supplier lacks has no instance.
 */
public final class Mobs1152 {
    private Mobs1152() {}

    /**
     * {@code attributeMap.registerAttribute(attribute)}: 1.21.1 maps hold exactly the attributes of the type's supplier, so this answers the existing
     * instance (null when the supplier does not have the attribute, which the mod then cannot set either).
     */
    public static AttributeInstance registerAttribute(AttributeMap map, Attribute attribute) {
        return MiddleCompat.mapGetInstance(map, attribute);
    }

    private static final java.util.Set<Object> REGISTERED = java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));

    /**
     * True the first time it is asked for an entity: the loader ({@code Attributes1152Pass}) calls a 1.15 entity's {@code registerAttributes()} at the end
     * of its constructors when this answers true, so the innermost constructor runs it once, as 1.15's {@code LivingEntity} constructor did.
     */
    public static boolean attributesOnce(Object entity) {
        return REGISTERED.add(entity);
    }

    /** {@code super.registerAttributes()}: the game class's attributes come from the type's supplier now; nothing to register. */
    public static void registerAttributes(Object entity) {}

    /** The level a 1.15 {@code IWorld} parameter stands for, as 1.16's {@code finalizeSpawn} takes it (every server level and region is one). */
    public static net.minecraft.world.level.ServerLevelAccessor serverAccessor(net.minecraft.world.level.LevelAccessor level) {
        return (net.minecraft.world.level.ServerLevelAccessor) level;
    }

    /** The server level of an entity, for calls that gained one in 1.16 (null on a client). */
    public static net.minecraft.server.level.ServerLevel serverLevel(net.minecraft.world.entity.Entity entity) {
        return entity.level() instanceof net.minecraft.server.level.ServerLevel s ? s : null;
    }

    /** 1.15's {@code entity.killed(victim)} on another entity. */
    public static void killed(net.minecraft.world.entity.Entity entity, net.minecraft.world.entity.LivingEntity victim) {
        net.minecraft.server.level.ServerLevel level = serverLevel(entity);
        if (level != null) entity.killedEntity(level, victim);
    }

    /** {@code super.killed(victim)}: 1.15's own did nothing for a mob. */
    public static void killedSuper(Object entity, net.minecraft.world.entity.LivingEntity victim) {}

    /** Bridge result: a 1.15 {@code getCollideBox()} (the box others collide with, null for none) as 1.16's {@code canBeCollidedWith()}. */
    public static boolean hasBox(net.minecraft.world.phys.AABB box) {
        return box != null;
    }

    /** 1.15's {@code throwable.getOwner()} answered a living entity (1.16: any entity). */
    public static net.minecraft.world.entity.LivingEntity livingOwner(net.minecraft.world.entity.projectile.Projectile projectile) {
        return projectile.getOwner() instanceof net.minecraft.world.entity.LivingEntity l ? l : null;
    }

    public static void setOwner(net.minecraft.world.entity.projectile.Projectile projectile, net.minecraft.world.entity.LivingEntity owner) {
        projectile.setOwner(owner);
    }

    // ------------------------------------------------------------------ the position a client last got from the server: three packed longs in 1.15

    public static long packedX(net.minecraft.world.entity.Entity entity) {
        return Math.round(entity.getPositionCodec().decode(0L, 0L, 0L).x * 4096.0);
    }

    public static long packedY(net.minecraft.world.entity.Entity entity) {
        return Math.round(entity.getPositionCodec().decode(0L, 0L, 0L).y * 4096.0);
    }

    public static long packedZ(net.minecraft.world.entity.Entity entity) {
        return Math.round(entity.getPositionCodec().decode(0L, 0L, 0L).z * 4096.0);
    }

    /** 1.15's {@code tamable.sitGoal} field: the goal a mod's {@code registerGoals} stored there and its other code reads back (1.16 dropped the field). */
    private static final java.util.concurrent.ConcurrentMap<Object, LegacySitGoal1152> SIT_GOALS = new com.google.common.collect.MapMaker().weakKeys().weakValues().makeMap();

    public static LegacySitGoal1152 sitGoal(net.minecraft.world.entity.TamableAnimal mob) {
        return SIT_GOALS.get(mob);
    }

    public static void setSitGoal(net.minecraft.world.entity.TamableAnimal mob, LegacySitGoal1152 goal) {
        if (goal == null) SIT_GOALS.remove(mob);
        else SIT_GOALS.put(mob, goal);
    }
}
