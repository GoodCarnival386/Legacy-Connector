package org.kylebeep.legacyconnector.compat.sodium;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_12_2.client.CornerLight1122;
import org.slf4j.LoggerFactory;

/**
 * PACK COMPAT (Sodium 0.8, mod id "sodium"): Sodium lights every face itself and never comes to the game's block renderer, where {@link CornerLight1122} steps
 * in. The faces of old mods' models that Forge lit corner by corner get those same numbers here, in place of the ones Sodium worked out: a face lying
 * inside its cube took the light and the shade of the block it looks at, so the rim behind a drawer's front was black. Read in Sodium 0.8.15.
 */
public final class SodiumCornerLight {
    private static final ThreadLocal<int[]> CORNERS = ThreadLocal.withInitial(() -> new int[32]);
    private static volatile Access access;
    private static volatile boolean failed;

    private SodiumCornerLight() {}

    /** Sodium starts with a block: what is known about the places around the last one is forgotten. */
    public static void nextBlock(BlockState state) {
        if (!failed && CornerLight1122.applies(state)) CornerLight1122.nextBlock();
    }

    /** After Sodium lit a face: writes Forge's light over it where that differs. {@code mode}: Sodium's {@code LightMode}. */
    public static void light(Object renderer, Object quad, Object mode, BlockAndTintGetter level, BlockState state, BlockPos pos) {
        if (failed || !CornerLight1122.applies(state)) return;
        try {
            Access a = access;
            if (a == null) access = a = new Access(renderer.getClass(), quad.getClass());
            light(a, renderer, quad, ((Enum<?>) mode).name().equals("SMOOTH"), level, state, pos);
        } catch (Throwable e) {
            failed = true;
            LoggerFactory.getLogger("LegacyConnector/Render").warn("Slanted and inset faces of old mods' models keep Sodium's light: this build of it has"
                    + " other members", e);
        }
    }

    static boolean light(Access a, Object renderer, Object quad, boolean smooth, BlockAndTintGetter level, BlockState state, BlockPos pos) throws Throwable {
        int[] corners = CORNERS.get();
        a.toVanilla.invokeExact(quad, corners, 0);
        Object data = a.data.invokeExact(renderer);
        return CornerLight1122.light(corners, (Direction) a.face.invokeExact(quad), (boolean) a.shade.invokeExact(quad), smooth, level, state, pos,
                (float[]) a.brightness.invokeExact(data), (int[]) a.lightmap.invokeExact(data));
    }

    /** The members of Sodium's block renderer, quad and light data. */
    static final class Access {
        final MethodHandle toVanilla, face, shade, data, brightness, lightmap;

        Access(Class<?> renderer, Class<?> quad) throws ReflectiveOperationException {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            toVanilla = lookup.unreflect(quad.getMethod("toVanilla", int[].class, int.class)).asType(MethodType.methodType(void.class, Object.class, int[].class, int.class));
            face = lookup.unreflect(quad.getMethod("nominalFace")).asType(MethodType.methodType(Direction.class, Object.class));
            shade = lookup.unreflect(quad.getMethod("hasShade")).asType(MethodType.methodType(boolean.class, Object.class));
            Field light = null;
            for (Class<?> c = renderer; c != null && light == null; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getName().equals("quadLightData")) light = f;
                }
            }
            if (light == null) throw new NoSuchFieldException("quadLightData");
            light.setAccessible(true);
            data = lookup.unreflectGetter(light).asType(MethodType.methodType(Object.class, Object.class));
            brightness = lookup.unreflectGetter(light.getType().getField("br")).asType(MethodType.methodType(float[].class, Object.class));
            lightmap = lookup.unreflectGetter(light.getType().getField("lm")).asType(MethodType.methodType(int[].class, Object.class));
        }
    }
}
