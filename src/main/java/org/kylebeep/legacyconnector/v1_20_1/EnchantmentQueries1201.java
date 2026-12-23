package org.kylebeep.legacyconnector.v1_20_1;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_16_5.migrate.EntityAi1165;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyProtectionEnchantment;
import org.slf4j.LoggerFactory;

/**
 * Enchantment getters of 1.14.4 to 1.20.1 that mods' mixins change and 1.21.1 no longer asks: {@code EnchantmentHelper.getMobLooting},
 * {@code getSweepingDamageRatio}, {@code getDepthStrider} and {@code getSneakingSpeedBonus} ({@code LegacyQueryMethodsMixin} puts them back with the modern game's own answer) and
 * {@code ProtectionEnchantment.getExplosionKnockbackAfterDampener} (on its stand-in). Each is asked where 1.20.1 asked it, only when a translated mixin
 * hooks it, and what the hooks make of the modern value is used.
 */
public final class EnchantmentQueries1201 {
    private static final String HELPER = "net/minecraft/world/item/enchantment/EnchantmentHelper";
    private static final String PROTECTION = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyProtectionEnchantment";
    /** 1.20.1's sneaking speed without Swift Sneak, the attribute's base value. */
    private static final float SNEAKING = 0.3F;

    private EnchantmentQueries1201() {}

    /** Asked after the classes are loaded, which is when their mixins are recorded. */
    private static final class Hooked {
        static {
            try {
                Class.forName(EnchantmentHelper.class.getName(), true, EnchantmentQueries1201.class.getClassLoader());
                Class.forName(LegacyProtectionEnchantment.class.getName(), true, EnchantmentQueries1201.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }

        static final boolean LOOTING = LegacyHookTargets.hooksAny(HELPER, Set.of("getMobLooting"));
        static final boolean SWEEPING = LegacyHookTargets.hooksAny(HELPER, Set.of("getSweepingDamageRatio"));
        static final boolean SNEAKING = LegacyHookTargets.hooksAny(HELPER, Set.of("getSneakingSpeedBonus"));
        static final boolean DEPTH = LegacyHookTargets.hooksAny(HELPER, Set.of("getDepthStrider"));
        static final boolean BLAST = LegacyHookTargets.hooksAny(PROTECTION, Set.of("getExplosionKnockbackAfterDampener"));
    }

    /** The modern looting level while the put-back getter is asked: its answer without hooks, and the sign that it is being asked. */
    private static final ThreadLocal<Integer> LOOTING_LEVEL = new ThreadLocal<>();

    /** The looting level of an entity, in loot tables. */
    public static int looting(Holder<Enchantment> enchantment, LivingEntity entity, int level) {
        // a handler that asks for the level itself gets the plain one
        if (!enchantment.is(Enchantments.LOOTING) || !Hooked.LOOTING || LOOTING_LEVEL.get() != null) return level;
        LOOTING_LEVEL.set(level);
        try {
            return Math.max(0, ask("getMobLooting", entity, level).intValue());
        } finally {
            LOOTING_LEVEL.remove();
        }
    }

    /** For the put-back {@code getMobLooting}: the level it answers without hooks. */
    public static int plainLooting(LivingEntity entity) {
        Integer asked = LOOTING_LEVEL.get();
        return asked != null ? asked : EntityAi1165.mobLooting(entity);
    }

    /** The share of a hit a sweep deals. */
    public static double sweeping(LivingEntity player, double ratio) {
        return Hooked.SWEEPING ? changed(ratio, (float) ratio, ask("getSweepingDamageRatio", player, (float) ratio).floatValue()) : ratio;
    }

    /** The sneaking speed of the local player; 1.20.1 kept it between nothing and full speed. */
    public static double sneaking(LivingEntity player, double speed) {
        if (!Hooked.SNEAKING) return speed;
        float plain = (float) speed - SNEAKING;
        return Math.max(0.0, Math.min(1.0, changed(speed, plain, ask("getSneakingSpeedBonus", player, plain).floatValue())));
    }

    /** For the put-back {@code getSneakingSpeedBonus}. */
    public static float plainSneaking(LivingEntity entity) {
        return entity.getAttributes().hasAttribute(Attributes.SNEAKING_SPEED) ? (float) entity.getAttributeValue(Attributes.SNEAKING_SPEED) - SNEAKING : 0.0F;
    }

    /** How far water is from slowing the entity (0 to 1); 1.20.1 asked for the Depth Strider level and counted up to 3. */
    public static double waterMovement(LivingEntity entity, double efficiency) {
        if (!Hooked.DEPTH) return efficiency;
        int plain = org.kylebeep.legacyconnector.v1_20_1.migrate.MiddleCompat.getDepthStrider(entity);
        return waterMovement(efficiency, plain, ask("getDepthStrider", entity, plain).intValue());
    }

    static double waterMovement(double efficiency, int plain, int hooked) {
        if (hooked == plain) return efficiency;
        return Math.max(0.0, Math.min(1.0, efficiency + (Math.min(hooked, 3) - Math.min(plain, 3)) / 3.0));
    }

    /** The modern value with the difference between what the getter answers and what it answers without hooks. */
    static double changed(double modern, float plain, float hooked) {
        return hooked == plain ? modern : modern + hooked - plain;
    }

    /** The explosion knockback resistance of an entity the blast pushes by {@code factor}. */
    public static double blastResistance(LivingEntity entity, double factor, double resistance) {
        if (!(factor > 0.0) || !Hooked.BLAST) return resistance;
        double left = LegacyProtectionEnchantment.getExplosionKnockbackAfterDampener(entity, factor);
        return resistance(resistance, factor, LegacyProtectionEnchantment.plainKnockback(entity, factor), left);
    }

    /** The game multiplies the push by (1 - resistance): the resistance that leaves {@code left} of {@code factor}, when the hooks changed {@code plain}. */
    static double resistance(double modern, double factor, double plain, double left) {
        return left == plain ? modern : 1.0 - left / factor;
    }

    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private static Number ask(String getter, LivingEntity entity, Number plain) {
        if (FAILED.contains(getter)) return plain;
        try {
            Method m = METHODS.get(getter);
            if (m == null) {
                m = EnchantmentHelper.class.getDeclaredMethod(getter, LivingEntity.class);
                m.setAccessible(true);
                METHODS.put(getter, m);
            }
            return (Number) m.invoke(null, entity);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (FAILED.add(getter)) LoggerFactory.getLogger("LegacyConnector").warn("EnchantmentHelper.{} of 1.20.1 failed (reported once)", getter, e);
            return plain;
        }
    }
}
