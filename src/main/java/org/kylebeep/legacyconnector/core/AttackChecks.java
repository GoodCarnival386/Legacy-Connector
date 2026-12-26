package org.kylebeep.legacyconnector.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Forge's LivingAttackEvent stands at the head of {@code attackEntityFrom}: before invulnerability, creative mode and the client's early return, so it
 * comes for every attempt on both sides. NeoForge's {@code LivingIncomingDamageEvent} comes after all of those. The hurt mixins of the in-place
 * pipeline ({@code LivingAttackEvent1201Mixin} and its player forms) ask here too, for the versions that register a check.
 */
public final class AttackChecks {
    /** True when a handler cancelled the attack. */
    @FunctionalInterface
    public interface Check {
        boolean canceled(LivingEntity victim, DamageSource source, float amount);
    }

    private static final List<Check> CHECKS = new CopyOnWriteArrayList<>();

    private AttackChecks() {}

    public static void add(Check check) {
        CHECKS.add(check);
    }

    /** Every version's event in turn, until one is cancelled. */
    public static boolean canceled(LivingEntity victim, DamageSource source, float amount) {
        for (Check check : CHECKS) {
            if (check.canceled(victim, source, amount)) return true;
        }
        return false;
    }
}
