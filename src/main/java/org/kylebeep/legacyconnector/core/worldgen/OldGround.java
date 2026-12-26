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
 * take the place of the game's where an old biome lies. At its border the two meet as two biomes met in the old game (ChunkProviderGenerate of 1.7.10,
 * ChunkGeneratorOverworld of 1.12.2 with its default settings, the same formula): the weighted mean over the 5x5 quarts around, in which the game's own land,
 * its rivers and its seas count with the height and the relief they have. All that follows from the land (caves, water, the height that structures and distant
 * terrain ask for) follows by itself. Land with no old biome within those two quarts is as it was.
 */
public final class OldGround {
    /** What lies on a place: {@code height} is NaN where the game's own land is. */
    public record Place(float height, float variation) {
        static final Place LAND = new Place(Float.NaN, 0);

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
    /** Quarts the old generator's mean looks to each side. */
    static final int REACH = 2;
    private static final int WIDE = TILE + 2 * REACH;
    private static final Cell[] NONE = new Cell[0];
    private static final double MIN_OFFSET = -1, MAX_OFFSET = 1.5, MIN_FACTOR = 0.1, MAX_FACTOR = 20;
    /** The lowest ground of the old game, its deep ocean: the mean's weights have no lower one. */
    private static final double LOWEST = -1.8;

    private final Places places;
    private final boolean amplified;
    private final PerlinNoise depth;
    private final Map<Long, Place[]> read = new ConcurrentHashMap<>();
    /** A tile's quarts, null where the game's land stays; {@link #NONE} without an old biome near. */
    private final Map<Long, Cell[]> tiles = new ConcurrentHashMap<>();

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

    /** What the land is made of at one place; {@code old}: how much of it is an old biome's, 0 to 1. */
    record Land(double old, double offset, double factor) {}

    /**
     * A quart with an old biome in reach. {@code near}: the 5x5 places, null when all are old and {@code land} is known; {@code noise}: the old generator's
     * depth noise there.
     */
    record Cell(Land land, Place[] near, double noise, boolean amplified) {
        /** {@code offset}, {@code factor}: the game's own land here. */
        Land with(double offset, double factor) {
            return land != null ? land : mean(near, noise, amplified, offset, factor);
        }
    }

    /** Null where the land is the game's own. */
    Cell at(int x, int z) {
        int tx = Math.floorDiv(x, TILE), tz = Math.floorDiv(z, TILE);
        Cell[] tile = tiles.get(key(tx, tz));
        if (tile == null) { // two threads may both make it, they get the same
            tile = make(tx, tz);
            if (tiles.size() >= KEPT) tiles.clear();
            tiles.put(key(tx, tz), tile);
        }
        return tile == NONE ? null : tile[Math.floorMod(z, TILE) * TILE + Math.floorMod(x, TILE)];
    }

    private Cell[] make(int tx, int tz) {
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
        var out = new Cell[TILE * TILE];
        for (int i = 0; i < out.length; i++) {
            var five = new Place[25];
            int old = 0;
            for (int k = 0; k < 25; k++) if ((five[k] = near[(i / TILE + k / 5) * WIDE + i % TILE + k % 5]).old()) old++;
            if (old == 0) continue;
            double noise = ModernTerrainShaper.depthNoise(depth, (tx * TILE + i % TILE) * 4, (tz * TILE + i / TILE) * 4);
            out[i] = old == 25 ? new Cell(mean(five, noise, amplified, 0, 1), null, noise, amplified) : new Cell(null, five, noise, amplified);
        }
        return out;
    }

    /**
     * The old generator's mean over the 5x5 quarts around a place: near ones and low ones count more, higher ones than the place's own half. The game's land counts
     * with its height here, as a number of the old kind.
     */
    private static Land mean(Place[] near, double noise, boolean amplified, double offset, double factor) {
        double zero = ModernTerrainShaper.centre(0, noise), one = ModernTerrainShaper.centre(1, noise) - zero;
        double modern = Math.max(LOWEST, ((offset * 128 + 128) / 8 - zero) / one);
        double here = near[12].old() ? height(near[12], amplified) : modern;
        double heights = 0, relief = 0, olds = 0, all = 0;
        for (int k = 0; k < 25; k++) {
            Place p = near[k];
            double h = p.old() ? height(p, amplified) : modern;
            int dx = k % 5 - 2, dz = k / 5 - 2;
            double weight = 10 / Math.sqrt(dx * dx + dz * dz + 0.2) / (Math.max(LOWEST, h) + 2);
            if (h > here) weight /= 2;
            all += weight;
            if (!p.old()) continue;
            double v = amplified && p.height > 0 ? 1 + p.variation * 4 : p.variation;
            olds += weight;
            heights += weight * h;
            relief += weight * (v * 0.9 + 0.1);
        }
        double old = olds / all, own = 1 - old;
        double mine = Mth.clamp(((zero + heights / olds * one) * 8 - 128) / 128, MIN_OFFSET, MAX_OFFSET);
        double narrow = relief / all + own * 0.75 / factor;
        return new Land(old, old * mine + own * offset, Mth.clamp(0.75 / Math.max(0.01, narrow), MIN_FACTOR, Math.max(MAX_FACTOR, factor)));
    }

    private static double height(Place p, boolean amplified) {
        return amplified && p.height > 0 ? 1 + p.height * 2 : p.height;
    }

    // ------------------------------------------------------------------ the game's density

    private enum Part { OFFSET, FACTOR, JAGGEDNESS }

    /** One of the three functions the game's land is made of, with the old ground in it; {@code offset} and {@code factor}: the game's own. */
    private record Mixed(DensityFunction own, DensityFunction offset, DensityFunction factor, Part part, OldGround ground) implements DensityFunction {
        @Override
        public double compute(FunctionContext at) {
            Cell cell = ground.at(at.blockX() >> 2, at.blockZ() >> 2);
            if (cell == null) return own.compute(at);
            Land land = cell.land != null ? cell.land : cell.with(offset.compute(at), factor.compute(at));
            double mine = own.compute(at);
            // beside chunks of a world from before 1.18 the game leads its land over to theirs
            double alpha = at.getBlender().blendOffsetAndFactor(at.blockX(), at.blockZ()).alpha();
            return Mth.lerp(alpha, mine, switch (part) {
                case OFFSET -> land.offset;
                case FACTOR -> land.factor;
                case JAGGEDNESS -> mine * (1 - land.old);
            });
        }

        @Override
        public void fillArray(double[] array, ContextProvider provider) {
            provider.fillAllDirectly(array, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Mixed(own.mapAll(visitor), offset.mapAll(visitor), factor.mapAll(visitor), part, ground));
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

        private DensityFunction of(Part part) {
            for (var e : parts.entrySet()) if (e.getValue() == part) return e.getKey();
            throw new IllegalStateException("no " + part);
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
            return ground == null ? f : DensityFunctions.flatCache(DensityFunctions.cache2d(new Mixed(holder.function().value(), of(Part.OFFSET), of(Part.FACTOR), part, ground)));
        }
    }
}
