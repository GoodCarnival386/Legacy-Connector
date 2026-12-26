package org.kylebeep.legacyconnector.v1_14_4.client;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.multiplayer.ClientLevel;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyDimension1152;
import org.slf4j.LoggerFactory;

/**
 * Forge 28's four sky methods of a mod's {@code Dimension} ({@code getSunBrightness}, {@code getSkyColor}, {@code getCloudColor},
 * {@code getStarBrightness}): its client level asked the dimension, whose own answer was the game's value. The 1.21.1 client level asks here
 * ({@code ClientLevelDimensionSky1144Mixin}); a dimension that overrides none of them costs one lookup. The same way for {@code getClearColorScale}
 * (MCP's {@code getVoidFogYFactor}, up to 1.15.2): how fast the fog darkens near the bottom of the dimension.
 */
public final class DimensionSky1144 {
    private static final ThreadLocal<Boolean> OWN = ThreadLocal.withInitial(() -> false);
    private static final Map<Class<?>, Set<String>> OVERRIDDEN = new ConcurrentHashMap<>();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
    private static final Set<String> NAMES = Set.of("getSunBrightness", "getSkyColor", "getCloudColor", "getStarBrightness", "getClearColorScale");

    private DimensionSky1144() {}

    /** The game's own value, without the dimension: Forge's {@code ...Body} methods. */
    public static <T> T own(Supplier<T> read) {
        boolean before = OWN.get();
        OWN.set(true);
        try {
            return read.get();
        } finally {
            OWN.set(before);
        }
    }

    /** Whether the level is a mod's dimension that answers one of the four itself. */
    public static boolean hasOwn(ClientLevel level) {
        LegacyDimension1152 dimension = LegacyDimension1152.ofMod(level);
        return dimension != null && !overridden(dimension.getClass()).isEmpty();
    }

    /** {@code current}, or what the level's 1.14.4 dimension makes of it when it overrides {@code method}. */
    public static <T> T ask(ClientLevel level, String method, T current, Function<LegacyDimension1152, T> call) {
        if (OWN.get()) return current;
        LegacyDimension1152 dimension = LegacyDimension1152.ofMod(level);
        if (dimension == null || !overridden(dimension.getClass()).contains(method)) return current;
        String key = dimension.getClass().getName() + "." + method;
        if (FAILED.contains(key)) return current;
        try {
            T answer = own(() -> call.apply(dimension));
            return answer == null ? current : answer;
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(key)) LoggerFactory.getLogger("LegacyConnector/1.14.4").error("{} failed; the game's own value is used from now on", key, e);
            return current;
        }
    }

    private static final Map<Class<?>, java.util.Optional<java.lang.reflect.Method>> LIGHTMAP = new ConcurrentHashMap<>();

    /**
     * Forge 1.14 and 1.15's {@code dimension.getLightmapColors(partialTicks, sunBrightness, skyLight, blockLight, colors)}, asked for each texel of the
     * light map of a level with a mod's dimension; the colours are a {@code float[3]} in 1.14 and a vector since 1.15.
     */
    public static void lightmap(ClientLevel level, float partialTicks, float sunBrightness, float skyLight, float blockLight, org.joml.Vector3f colours) {
        LegacyDimension1152 dimension = LegacyDimension1152.ofMod(level);
        if (dimension != null) lightmapOf(dimension, partialTicks, sunBrightness, skyLight, blockLight, colours);
    }

    /** The call itself, on any object that declares the method. */
    static void lightmapOf(Object dimension, float partialTicks, float sunBrightness, float skyLight, float blockLight, org.joml.Vector3f colours) {
        java.lang.reflect.Method method = LIGHTMAP.computeIfAbsent(dimension.getClass(), DimensionSky1144::lightmapMethod).orElse(null);
        if (method == null) return;
        try {
            if (method.getParameterTypes()[4] == float[].class) {
                float[] rgb = {colours.x(), colours.y(), colours.z()};
                method.invoke(dimension, partialTicks, sunBrightness, skyLight, blockLight, rgb);
                colours.set(rgb[0], rgb[1], rgb[2]);
            } else {
                method.invoke(dimension, partialTicks, sunBrightness, skyLight, blockLight, colours);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LIGHTMAP.put(dimension.getClass(), java.util.Optional.empty());
            LoggerFactory.getLogger("LegacyConnector/1.14.4").error("{}.getLightmapColors failed; the game's own light is used from now on",
                    dimension.getClass().getName(), e);
        }
    }

    private static java.util.Optional<java.lang.reflect.Method> lightmapMethod(Class<?> type) {
        for (Class<?> c = type; c != null && c != LegacyDimension1152.class && c != Object.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (!m.getName().equals("getLightmapColors") || p.length != 5 || p[4] != float[].class && p[4] != org.joml.Vector3f.class) continue;
                if (p[0] != float.class || p[1] != float.class || p[2] != float.class || p[3] != float.class) continue;
                m.setAccessible(true);
                return java.util.Optional.of(m);
            }
        }
        return java.util.Optional.empty();
    }

    /** Which of them a dimension class declares itself (or a class between it and the layer's). */
    public static Set<String> overridden(Class<?> type) {
        return OVERRIDDEN.computeIfAbsent(type, t -> {
            Set<String> out = new java.util.HashSet<>();
            for (Class<?> c = t; c != null && c != LegacyDimension1152.class; c = c.getSuperclass()) {
                for (java.lang.reflect.Method m : c.getDeclaredMethods()) if (NAMES.contains(m.getName()) && !m.isSynthetic()) out.add(m.getName());
            }
            return Set.copyOf(out);
        });
    }
}
