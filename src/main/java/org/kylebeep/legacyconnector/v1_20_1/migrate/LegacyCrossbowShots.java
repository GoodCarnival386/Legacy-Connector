package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

/**
 * 1.20.1's crossbow handed each projectile of a mob to {@code CrossbowAttackMob.shootCrossbowProjectile(target, crossbow, projectile, angle)}, which aimed
 * and shot it; 1.21.1's {@code CrossbowItem.shootProjectile} aims itself and asks no mob. A shooter that has the method (a mod's own crossbow mob
 * overrides it to aim, turn or replace the shot; the pillager and the piglin get it back for mods' hooks) is asked again. The put-back default goes on
 * with 1.21.1's own shot, so a mob nobody hooks shoots as before.
 */
public final class LegacyCrossbowShots {
    private LegacyCrossbowShots() {}

    private static final MethodType SHAPE = MethodType.methodType(void.class, LivingEntity.class, ItemStack.class, Projectile.class, float.class);
    private static final ClassValue<MethodHandle[]> SHOOTERS = new ClassValue<>() {
        @Override
        protected MethodHandle[] computeValue(Class<?> type) {
            try {
                return new MethodHandle[] {MethodHandles.publicLookup().findVirtual(type, "shootCrossbowProjectile", SHAPE)
                        .asType(SHAPE.insertParameterTypes(0, LivingEntity.class))};
            } catch (ReflectiveOperationException | LinkageError none) {
                return new MethodHandle[0];
            }
        }
    };
    private static final ThreadLocal<Runnable> SHOT = new ThreadLocal<>();

    /** Whether the shooter's own method took the shot; {@code shot}: what 1.21.1 does with it. */
    public static boolean shoot(LivingEntity shooter, LivingEntity target, Projectile projectile, float angle, Runnable shot) {
        if (shooter == null || target == null) return false;
        MethodHandle[] own = SHOOTERS.get(shooter.getClass());
        if (own.length == 0) return false;
        Runnable before = SHOT.get();
        SHOT.set(shot);
        try {
            own[0].invokeExact(shooter, target, crossbow(shooter), projectile, angle);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        } finally {
            if (before == null) SHOT.remove();
            else SHOT.set(before);
        }
        return true;
    }

    /** The put-back default: 1.21.1's shot when the crossbow asked, else (a mod's direct call) 1.20.1's. */
    public static void vanilla(LivingEntity user, LivingEntity target, Projectile projectile, float angle, float velocity) {
        Runnable shot = SHOT.get();
        if (shot != null) shot.run();
        else Round13Compat.shootCrossbowProjectile(user, target, projectile, angle, velocity);
    }

    private static ItemStack crossbow(LivingEntity shooter) {
        ItemStack main = shooter.getMainHandItem();
        return main.getItem() instanceof CrossbowItem || !(shooter.getOffhandItem().getItem() instanceof CrossbowItem) ? main : shooter.getOffhandItem();
    }
}
