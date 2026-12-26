package org.kylebeep.legacyconnector.core.worldgen;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.kylebeep.legacyconnector.core.terrain.ModernTerrainShaper;

/**
 * The ground under old mods' biomes has the height and the relief the old game gave them. Up to 1.12 a biome's own two numbers made its land: a swamp of -0.2
 * lay half under water, hills of 1.1 stood at y 82. Today the land comes from the climate and a biome only lies on it.
 *
 * <p>The game's density still has the old shape, {@code 4 * min(d, d / 4) + noise} with {@code d = (offset + (128 - y) / 128) * factor} and the same noise, so
 * the old numbers are an offset and a factor: the old generator's surface y as {@code offset = (y - 128) / 128}, and {@code factor = 0.75 / variation}. They
 * take the place of the game's where an old biome lies, and pass into them at its border. All that follows from the land (caves, water, the height that
 * structures and distant terrain ask for) follows by itself. Land of the game's own biomes away from that border is as it was.
 */
public final class OldGround {
    /** What lies on a place: {@code height} is NaN where no old biome gives the land its form. {@code water}: rivers and seas, which keep their beds. */
    public record Place(float height, float variation, boolean water) {
        static final Place LAND = new Place(Float.NaN, 0, false), WATER = new Place(Float.NaN, 0, true);

        boolean old() {
            return !Float.isNaN(height);
        }
    }

    /** The biome of the surface at a quart position. */
    @FunctionalInterface
    public interface Places {
        Place at(int x, int z);
    }

    /** Quarts a side of the squares that are worked out and kept. */
    static final int TILE = 16;
    private static final int KEPT = 2048;
    /** Quarts from one land to the other at a border, half of them on each side; quarts from a river's bank to the full old ground. */
    static final int BORDER = 8, BANK = 6;
    private static final int REACH = 8, WIDE = TILE + 2 * REACH;
    private static final float[] NONE = new float[0];
    private static final double MIN_OFFSET = -1, MAX_OFFSET = 1.5, MIN_FACTOR = 0.1, MAX_FACTOR = 20;

    private final Places places;
    private final boolean amplified;
    private final PerlinNoise depth;
    private final Map<Long, Place[]> read = new ConcurrentHashMap<>();
    /** Weight, offset and factor of a tile's quarts; {@link #NONE} without an old biome near. */
    private final Map<Long, float[]> tiles = new ConcurrentHashMap<>();

    public OldGround(long seed, boolean amplified, Places places) {
        this.places = places;
        this.amplified = amplified;
        depth = PerlinNoise.createLegacyForBlendedNoise(new XoroshiroRandomSource(seed ^ 0x67726F756E64L), IntStream.rangeClosed(-15, 0));
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private Place[] read(int tx, int tz) {
        Place[] tile = read.get(key(tx, tz));
        if (tile != null) return tile;
        tile = new Place[TILE * TILE];
        for (int i = 0; i < tile.length; i++) tile[i] = places.at(tx * TILE + i % TILE, tz * TILE + i / TILE);
        if (read.size() >= KEPT) read.clear();
        read.put(key(tx, tz), tile);
        return tile;
    }

    /** How much of the ground at a quart position is the old one: 0 to 1. */
    double weight(int x, int z) {
        return value(x, z, 0);
    }

    double offset(int x, int z) {
        return value(x, z, 1);
    }

    double factor(int x, int z) {
        return value(x, z, 2);
    }

    private double value(int x, int z, int which) {
        int tx = Math.floorDiv(x, TILE), tz = Math.floorDiv(z, TILE);
        float[] tile = tiles.get(key(tx, tz));
        if (tile == null) { // two threads may both make it, they get the same
            tile = make(tx, tz);
            if (tiles.size() >= KEPT) tiles.clear();
            tiles.put(key(tx, tz), tile);
        }
        return tile == NONE ? 0 : tile[(Math.floorMod(z, TILE) * TILE + Math.floorMod(x, TILE)) * 3 + which];
    }

    private float[] make(int tx, int tz) {
        var near = new Place[WIDE * WIDE];
        boolean any = false;
        for (int az = -1; az <= 1; az++) for (int ax = -1; ax <= 1; ax++) {
            Place[] from = read(tx + ax, tz + az);
            for (int i = 0; i < from.length; i++) {
                int x = ax * TILE + i % TILE + REACH, z = az * TILE + i / TILE + REACH;
                if (x < 0 || z < 0 || x >= WIDE || z >= WIDE) continue;
                near[z * WIDE + x] = from[i];
                any |= from[i].old();
            }
        }
        if (!any) return NONE;
        var out = new float[TILE * TILE * 3];
        var land = new double[2];
        for (int i = 0; i < TILE * TILE; i++) {
            int x = i % TILE + REACH, z = i / TILE + REACH;
            Place here = near[z * WIDE + x], nearest = here;
            if (here.water) continue;
            double other = REACH, water = REACH;
            for (int dz = -REACH + 1; dz < REACH; dz++) for (int dx = -REACH + 1; dx < REACH; dx++) {
                Place p = near[(z + dz) * WIDE + x + dx];
                if (p.old() == here.old() && !p.water) continue;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (p.water) water = Math.min(water, d);
                else if (d < other) {
                    other = d;
                    if (!here.old()) nearest = p;
                }
            }
            if (!nearest.old()) continue;
            double in = here.old() ? other - 0.5 : 0.5 - other;
            double weight = smooth(in / BORDER + 0.5) * smooth((water - 0.5) / BANK);
            if (weight <= 0) continue;
            blend(near, x, z, nearest, land);
            double noise = ModernTerrainShaper.depthNoise(depth, (tx * TILE + i % TILE) * 4, (tz * TILE + i / TILE) * 4);
            out[i * 3] = (float) weight;
            out[i * 3 + 1] = (float) Mth.clamp((ModernTerrainShaper.centre(land[0], noise) * 8 - 128) / 128, MIN_OFFSET, MAX_OFFSET);
            out[i * 3 + 2] = (float) Mth.clamp(0.75 / Math.max(0.01, land[1] * 0.9 + 0.1), MIN_FACTOR, MAX_FACTOR);
        }
        return out;
    }

    private static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** The old generator's mean over the 5x5 quarts around a place: near ones and low ones count more, higher ones than the place's own half. */
    private void blend(Place[] near, int x, int z, Place own, double[] out) {
        double height = 0, variation = 0, weights = 0;
        for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) {
            Place p = near[(z + dz) * WIDE + x + dx];
            if (!p.old()) continue;
            double h = p.height, v = p.variation;
            if (amplified && h > 0) {
                h = 1 + h * 2;
                v = 1 + v * 4;
            }
            double weight = 10 / Math.sqrt(dx * dx + dz * dz + 0.2) / Math.max(0.1, h + 2);
            if (p.height > own.height) weight /= 2;
            height += h * weight;
            variation += v * weight;
            weights += weight;
        }
        boolean high = amplified && own.height > 0;
        out[0] = weights > 0 ? height / weights : high ? 1 + own.height * 2 : own.height;
        out[1] = weights > 0 ? variation / weights : high ? 1 + own.variation * 4 : own.variation;
    }

    // ------------------------------------------------------------------ the game's density

    private enum Part { OFFSET, FACTOR, JAGGEDNESS }

    /** One of the three functions the game's land is made of, with the old ground in it. */
    private record Mixed(DensityFunction own, Part part, OldGround ground) implements DensityFunction {
        @Override
        public double compute(FunctionContext at) {
            double mine = own.compute(at);
            int x = at.blockX() >> 2, z = at.blockZ() >> 2;
            double weight = ground.weight(x, z);
            if (weight == 0) return mine;
            // beside chunks of a world from before 1.18 the game leads its land over to theirs
            weight *= at.getBlender().blendOffsetAndFactor(at.blockX(), at.blockZ()).alpha();
            return switch (part) {
                case OFFSET -> Mth.lerp(weight, mine, ground.offset(x, z));
                case FACTOR -> Mth.lerp(weight, mine, ground.factor(x, z));
                case JAGGEDNESS -> mine * (1 - weight);
            };
        }

        @Override
        public void fillArray(double[] array, ContextProvider provider) {
            provider.fillAllDirectly(array, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Mixed(own.mapAll(visitor), part, ground));
        }

        @Override
        public double minValue() {
            return Math.min(own.minValue(), part == Part.OFFSET ? MIN_OFFSET : part == Part.FACTOR ? MIN_FACTOR : 0);
        }

        @Override
        public double maxValue() {
            return Math.max(own.maxValue(), part == Part.OFFSET ? MAX_OFFSET : part == Part.FACTOR ? MAX_FACTOR : 0);
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return own.codec();
        }
    }

    /** Whether the settings' land is the amplified one, which the old game had too. */
    static boolean amplified(NoiseGeneratorSettings settings, HolderGetter<DensityFunction> functions) {
        return new Wiring(functions, "overworld_amplified", null).in(settings);
    }

    /** The settings with the old ground in their land; null for land that is not made of the game's own offset and factor (a data pack's). */
    public static NoiseGeneratorSettings wire(NoiseGeneratorSettings settings, HolderGetter<DensityFunction> functions, OldGround ground) {
        for (String land : new String[] {"overworld", "overworld_large_biomes", "overworld_amplified"}) {
            var wiring = new Wiring(functions, land, ground);
            var router = settings.noiseRouter().mapAll(wiring);
            if (!wiring.found.contains(Part.OFFSET) || !wiring.found.contains(Part.FACTOR)) continue;
            return new NoiseGeneratorSettings(settings.noiseSettings(), settings.defaultBlock(), settings.defaultFluid(), router, settings.surfaceRule(), settings.spawnTarget(),
                    settings.seaLevel(), settings.disableMobGeneration(), settings.aquifersEnabled(), settings.oreVeinsEnabled(), settings.useLegacyRandomSource());
        }
        return null;
    }

    /** Puts {@link Mixed} around the registered offset, factor and jaggedness, wherever the router names them. */
    private static final class Wiring implements DensityFunction.Visitor {
        final java.util.Set<Part> found = java.util.EnumSet.noneOf(Part.class);
        private final Map<DensityFunction, Part> parts = new HashMap<>();
        private final OldGround ground;

        Wiring(HolderGetter<DensityFunction> functions, String land, OldGround ground) {
            this.ground = ground;
            for (Part part : Part.values()) {
                var name = ResourceLocation.withDefaultNamespace(land + "/" + part.name().toLowerCase(java.util.Locale.ROOT));
                // a router's functions are rebuilt from the inside as they are visited: the registered one is compared in the same form
                functions.get(ResourceKey.create(Registries.DENSITY_FUNCTION, name)).ifPresent(f -> parts.put(f.value().mapAll(d -> d), part));
            }
        }

        boolean in(NoiseGeneratorSettings settings) {
            settings.noiseRouter().mapAll(this);
            return found.contains(Part.OFFSET);
        }

        @Override
        public DensityFunction apply(DensityFunction f) {
            if (!(f instanceof DensityFunctions.HolderHolder holder)) return f;
            Part part = parts.get(holder.function().value());
            if (part == null) return f;
            found.add(part);
            return ground == null ? f : DensityFunctions.flatCache(DensityFunctions.cache2d(new Mixed(holder.function().value(), part, ground)));
        }
    }
}
