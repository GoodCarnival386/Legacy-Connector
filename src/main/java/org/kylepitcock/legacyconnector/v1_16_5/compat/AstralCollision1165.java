package org.kylepitcock.legacyconnector.v1_16_5.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * MOD COMPAT (Astral Sorcery 1.16.5, checked against 1.13.12; mod id "astralsorcery"): the mod's collision handlers (the Aevitas mantle's walkable air
 * under a player) reached 1.16's movement through two JavaScript coremods, whose targets 1.17 replaced:
 * <ul>
 * <li>{@code add_custom_entity_collision}: {@code ASMHookEndpoint.wrapCustomEntityCollision(Vec3, Entity)} after the allowed movement of
 * {@code Entity.collideBoundingBoxHeuristically}'s first branch, taken for a movement along at most one axis;</li>
 * <li>{@code add_custom_voxel_collision}: the mod's extra boxes ({@code CollisionManager.getAdditionalBoundingBoxes}) handed out as collision shapes by
 * the block collision stream ({@code VoxelShapeSpliterator}), each one that touches the stream's area grown by 1e-7, which the other branch (any other
 * movement) collided with.</li>
 * </ul>
 * 1.21 sends every movement through {@code Entity.collideBoundingBox}; {@code AstralCollision1165Mixin} does the same two things there (the boxes join the colliders {@code collectColliders} gathers), chosen by the
 * same test. Collision checks other than movement (1.16's other users of the stream) are not covered. Does nothing without the mod.
 */
public final class AstralCollision1165 {
    private static final String ENDPOINT = "hellfirepvp.astralsorcery.common.util.ASMHookEndpoint";
    private static final String MANAGER = "hellfirepvp.astralsorcery.common.util.collision.CollisionManager";
    private static volatile boolean resolved;
    private static MethodHandle entityHook;
    private static MethodHandle needs;
    private static MethodHandle boxes;
    private static int failures;
    /** The movement of the {@code collideBoundingBox} call running on this thread; only written while the mod is installed. */
    private static final ThreadLocal<Vec3> MOVEMENT = new ThreadLocal<>();

    private AstralCollision1165() {}

    /** 1.16's {@code collideBoundingBoxHeuristically} took its first branch (and the entity hook) when two of the three components were zero. */
    public static boolean alongOneAxis(Vec3 movement) {
        boolean x = movement.x == 0.0, y = movement.y == 0.0, z = movement.z == 0.0;
        return x && y || x && z || y && z;
    }

    /** The entity hook on the allowed movement of a movement along one axis. */
    public static Vec3 wrap(Vec3 allowed, Entity entity, Vec3 movement) {
        if (entity == null || !alongOneAxis(movement) || !resolve()) return allowed;
        try {
            Vec3 out = (Vec3) entityHook.invokeExact(allowed, entity);
            return out == null ? allowed : out;
        } catch (Throwable t) {
            return failed(t, allowed);
        }
    }

    /** Start of {@code collideBoundingBox}: remembers its movement for {@link #withExtraBoxes}. Nothing without the mod. */
    public static void enter(Vec3 movement) {
        if (resolve()) MOVEMENT.set(movement);
    }

    /** The block collisions of any other movement, with the mod's extra boxes that touch {@code area} appended. */
    public static List<VoxelShape> withExtraBoxes(List<VoxelShape> blocks, Entity entity, AABB area) {
        if (entity == null || !resolve()) return blocks;
        Vec3 movement = MOVEMENT.get();
        if (movement == null || alongOneAxis(movement)) return blocks;
        List<VoxelShape> extra;
        try {
            if (!(boolean) needs.invokeExact(entity)) return blocks;
            @SuppressWarnings("unchecked")
            List<AABB> list = (List<AABB>) boxes.invokeExact(entity);
            if (list == null || list.isEmpty()) return blocks;
            VoxelShape reach = Shapes.create(area.inflate(1.0E-7));
            extra = new ArrayList<>(list.size());
            for (AABB box : list) {
                VoxelShape shape = Shapes.create(box);
                if (Shapes.joinIsNotEmpty(shape, reach, BooleanOp.AND)) extra.add(shape);
            }
        } catch (Throwable t) {
            return failed(t, blocks);
        }
        if (extra.isEmpty()) return blocks;
        List<VoxelShape> all = new ArrayList<>(blocks);
        all.addAll(extra);
        return all;
    }

    private static <T> T failed(Throwable t, T fallback) {
        if (t instanceof Error e && !(e instanceof LinkageError)) throw e;
        if (failures++ < 3) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Compat").warn("Astral Sorcery's collision hook failed", t);
        if (failures > 20) entityHook = null;
        return fallback;
    }

    private static boolean resolve() {
        if (!resolved) {
            synchronized (AstralCollision1165.class) {
                if (!resolved) {
                    try {
                        ClassLoader loader = AstralCollision1165.class.getClassLoader();
                        Class<?> endpoint = Class.forName(ENDPOINT, true, loader);
                        Class<?> manager = Class.forName(MANAGER, true, loader);
                        var lookup = MethodHandles.publicLookup();
                        entityHook = lookup.findStatic(endpoint, "wrapCustomEntityCollision", MethodType.methodType(Vec3.class, Vec3.class, Entity.class));
                        needs = lookup.findStatic(manager, "needsCustomCollision", MethodType.methodType(boolean.class, Entity.class));
                        boxes = lookup.findStatic(manager, "getAdditionalBoundingBoxes", MethodType.methodType(List.class, Entity.class));
                    } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException | LinkageError absent) {
                        entityHook = null; // not installed, or another version without these hooks (the 1.12.2 mod)
                    }
                    resolved = true;
                }
            }
        }
        return entityHook != null;
    }
}
