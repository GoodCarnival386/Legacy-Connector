package org.kylebeep.legacyconnector.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;

/**
 * The ticks of entities that ride others. NeoForge posts {@code EntityTickEvent} for an entity the level ticks itself; a rider is ticked through its
 * vehicle and gets none, so what Forge posted in {@code LivingEntity.tick} (LivingUpdateEvent, LivingTickEvent) is missed: {@code PassengerTickMixin}
 * asks here before the rider's tick.
 */
public final class PassengerTicks {
    private static final List<Predicate<Entity>> HOOKS = new CopyOnWriteArrayList<>();

    private PassengerTicks() {}

    /** A version's event bridge: posts its event for the rider, true when a handler cancelled it. */
    public static void add(Predicate<Entity> hook) {
        HOOKS.add(hook);
    }

    /** Every version's event in turn; true (the rider is not ticked) once one is cancelled. */
    public static boolean canceled(Entity rider) {
        for (Predicate<Entity> hook : HOOKS) {
            if (hook.test(rider)) return true;
        }
        return false;
    }
}
