package org.kylepitcock.legacyconnector.v1_20_1;

import java.lang.reflect.Method;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Asks the 1.20.1 query methods that {@code LegacyQueryMethodsMixin} put back on {@code EnchantmentHelper} where 1.20.1 asked them, so that mods' injections
 * into them act again: {@code getFireAspect} after a living attacker's melee hit lands (1.20.1's {@code Player.attack} / {@code Mob.doHurtTarget}: the target
 * burns {@code level * 4} seconds). The method itself answers 0, so without such an injection nothing changes. {@code hasAquaAffinity} is asked by
 * {@code Player.getDigSpeed} underwater ({@code PlayerAquaAffinityLegacy1201Mixin}); {@code ServerPlayer.createEndPlatform} by the End portal
 * ({@code EndPortalBlockEndPlatformLegacy1201Mixin}).
 */
public final class LegacyQueries1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");
    private static Method fireAspect;
    private static Method aquaAffinity;
    private static boolean aquaFailed;
    private static Method endPlatform;
    private static boolean endPlatformFailed;
    private static boolean failed;

    private LegacyQueries1201() {
    }

    public static void enable(IEventBus bus) {
        bus.addListener(LegacyQueries1201::onDamaged);
    }

    private static void onDamaged(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker || source.is(DamageTypeTags.IS_PROJECTILE)) return;
        if (!source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MOB_ATTACK) && !source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) return;
        int level = fireAspect(attacker);
        if (level > 0) event.getEntity().igniteForSeconds(level * 4);
    }

    /** 1.20.1's {@code EnchantmentHelper.getFireAspect(attacker)} as mods' injections answer it (0 without one, or when the method is absent). */
    public static int fireAspect(LivingEntity attacker) {
        Method m = method();
        if (m == null) return 0;
        try {
            return (int) m.invoke(null, attacker);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!failed) LOG.warn("1.20.1 EnchantmentHelper.getFireAspect failed (reported once): {}", e.toString());
            failed = true;
            return 0;
        }
    }

    /** 1.20.1's {@code EnchantmentHelper.hasAquaAffinity(entity)} as mods' injections answer it (false when the method is absent or fails). */
    public static boolean aquaAffinity(LivingEntity entity) {
        Method m = aquaMethod();
        if (m == null) return false;
        try {
            return (boolean) m.invoke(null, entity);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!aquaFailed) LOG.warn("1.20.1 EnchantmentHelper.hasAquaAffinity failed (reported once): {}", e.toString());
            aquaFailed = true;
            aquaAffinity = null;
            return false;
        }
    }

    private static synchronized Method aquaMethod() {
        if (aquaAffinity != null || aquaFailed) return aquaAffinity;
        try {
            Method m = EnchantmentHelper.class.getDeclaredMethod("hasAquaAffinity", LivingEntity.class);
            m.setAccessible(true);
            aquaAffinity = m;
        } catch (ReflectiveOperationException | RuntimeException e) {
            aquaFailed = true;
        }
        return aquaAffinity;
    }

    /**
     * 1.20.1's {@code ServerPlayer.createEndPlatform(level, spawn)} with mods' injections (the put-back method builds 1.21.1's platform). False when the
     * method is absent or fails: the caller builds 1.21.1's platform itself.
     */
    public static boolean endPlatform(ServerPlayer player, ServerLevel level, BlockPos spawn) {
        Method m = endPlatformMethod();
        if (m == null) return false;
        try {
            m.invoke(player, level, spawn);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!endPlatformFailed) LOG.warn("1.20.1 ServerPlayer.createEndPlatform failed (reported once): {}", e.toString());
            endPlatformFailed = true;
            endPlatform = null;
            return false;
        }
    }

    private static synchronized Method endPlatformMethod() {
        if (endPlatform != null || endPlatformFailed) return endPlatform;
        try {
            Method m = ServerPlayer.class.getDeclaredMethod("createEndPlatform", ServerLevel.class, BlockPos.class);
            m.setAccessible(true);
            endPlatform = m;
        } catch (ReflectiveOperationException | RuntimeException e) {
            endPlatformFailed = true;
        }
        return endPlatform;
    }

    private static synchronized Method method() {
        if (fireAspect != null || failed) return fireAspect;
        try {
            Method m = EnchantmentHelper.class.getDeclaredMethod("getFireAspect", LivingEntity.class);
            m.setAccessible(true);
            fireAspect = m;
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
        }
        return fireAspect;
    }
}
