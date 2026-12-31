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
    private static final MethodType AIM = MethodType.methodType(void.class, LivingEntity.class, LivingEntity.class, Projectile.class, float.class,
            float.class);
    private static final ClassValue<MethodHandle[]> SHOOTERS = methods(SHAPE);
    private static final ClassValue<MethodHandle[]> AIMERS = methods(AIM);

    /** A class's {@code shootCrossbowProjectile} of that shape, with the receiver typed LivingEntity; empty when it has none. */
    private static ClassValue<MethodHandle[]> methods(MethodType shape) {
        return new ClassValue<>() {
            @Override
            protected MethodHandle[] computeValue(Class<?> type) {
                MethodHandle found = null;
                try {
                    found = MethodHandles.publicLookup().findVirtual(type, "shootCrossbowProjectile", shape);
                } catch (ReflectiveOperationException | LinkageError notPublic) {
                    // a mob class that is not public
                    OwnMethods1201.Own own = OwnMethods1201.nearest(type, OwnMethods1201::belowTheGame, "shootCrossbowProjectile", void.class,
                            shape.parameterArray());
                    if (own != null) found = own.handle();
                }
                return found == null ? new MethodHandle[0] : new MethodHandle[] {found.asType(shape.insertParameterTypes(0, LivingEntity.class))};
            }
        };
    }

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

    /**
     * A mod's call of the four-argument method: false when the mob has none. No engine shot is pending then, so a default the method reaches shoots
     * the projectile it was given, 1.20.1's way.
     */
    static boolean ask(LivingEntity shooter, LivingEntity target, ItemStack crossbow, Projectile projectile, float angle) {
        MethodHandle[] own = SHOOTERS.get(shooter.getClass());
        if (own.length == 0) return false;
        given(() -> {
            try {
                own[0].invokeExact(shooter, target, crossbow, projectile, angle);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new IllegalStateException(e);
            }
        });
        return true;
    }

    /** The same for the five-argument method. */
    static boolean aim(LivingEntity shooter, LivingEntity user, LivingEntity target, Projectile projectile, float angle, float velocity) {
        MethodHandle[] own = AIMERS.get(shooter.getClass());
        if (own.length == 0) return false;
        given(() -> {
            try {
                own[0].invokeExact(shooter, user, target, projectile, angle, velocity);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new IllegalStateException(e);
            }
        });
        return true;
    }

    private static void given(Runnable call) {
        Runnable before = SHOT.get();
        SHOT.remove();
        try {
            call.run();
        } finally {
            if (before != null) SHOT.set(before);
        }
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
