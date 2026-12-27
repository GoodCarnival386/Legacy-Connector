package org.kylebeep.legacyconnector.core.worldgen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.neoforged.neoforge.common.Tags;
import org.kylebeep.legacyconnector.core.LegacyConfig;
import org.kylebeep.legacyconnector.mixin.BiomeSourcePossibleBiomesAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The biome map of an old version (up to 1.12 a stack of layers), laid over the modern overworld: the old layers draw the mods' biomes from the climate
 * lists, with the special places, hill variants and layers of the mods, so a biome has the share of the land and the size of area it had there.
 *
 * <p>Only the start of the stack is the modern world's: which climate a cell has (hot, warm, cool, icy) comes from the modern temperature, and every
 * cell is land. Where the map then says a mod's biome and the modern place is ordinary land, the place gets it. Oceans, shores, peaks and caves stay as the
 * modern terrain has them (a mod may have its own biome for a shore or a river), and so does all land for which the map says one of the game's own biomes: that is the modern game's to choose, or
 * TerraBlender's and other mods'. This is the same with and without TerraBlender.
 */
public final class OldBiomeMap {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Biomes");

    /** The land climates of the old layers, by the numbers they use. */
    public static final int HOT = 1, WARM = 2, COOL = 3, ICY = 4;

    /** How much relief the old version gave a biome. {@code LOW}: flat as well, and below the sea's level (a swamp). */
    public enum Relief { LOW, FLAT, ROLLING, HIGH }

    /**
     * A mod's biome the old map can have on land. {@code river}: the mod's biome a river through it becomes, null for an ordinary river; {@code shore}: the
     * one between it and the sea, null for an ordinary beach.
     */
    public record Drawn(int id, ResourceKey<Biome> biome, Relief relief, ResourceKey<Biome> river, ResourceKey<Biome> shore) {
        public Drawn(int id, ResourceKey<Biome> biome, Relief relief, ResourceKey<Biome> river) {
            this(id, biome, relief, river, null);
        }
    }

    /** The climate of a cell of the old climate layer. */
    @FunctionalInterface
    public interface Cells {
        int climate(int cellX, int cellZ);
    }

    /** The finished map without rivers, 4 blocks a number. Read by one thread at a time. */
    @FunctionalInterface
    public interface Layers {
        int[] read(int x, int z, int width, int depth);
    }

    /** An old version with mods that have biomes. */
    public interface Source {
        String version();

        /** How many numbers of the finished map one cell of the climate layer is wide. */
        int cell();

        /** The mods' biomes its land can have, as the mods are now. */
        List<Drawn> biomes();

        Layers open(long seed, Cells cells);
    }

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();
    private static volatile List<World> worlds = List.of();

    private OldBiomeMap() {}

    public static void add(Source source) {
        SOURCES.add(source);
    }

    /** For tests: takes a source out again. */
    static void remove(Source source) {
        SOURCES.remove(source);
    }

    public static boolean hasSource() {
        return !SOURCES.isEmpty();
    }

    /** The entries no old map places: other versions' biomes, and those in the place of an ocean, which the map laid over the land does not have. */
    static List<BiomePlacement.Entry> uncovered(List<BiomePlacement.Entry> entries) {
        Set<ResourceKey<Biome>> covered = new java.util.HashSet<>();
        for (Source s : SOURCES) for (Drawn d : s.biomes()) covered.add(d.biome);
        if (covered.isEmpty()) return entries;
        return entries.stream().filter(e -> !covered.contains(e.biome()) || e.analog().location().getPath().contains("ocean")).toList();
    }

    /** Whether biomes are placed as {@code source} is asked: a copy of its climate table does not have them. */
    public static boolean placesIn(net.minecraft.world.level.biome.BiomeSource source) {
        for (World w : worlds) if (CopiedBiomeSource.same(w.source, source)) return true;
        return false;
    }

    /**
     * The old climate of a modern temperature. The borders share the land out as the old layers did: 20 % hot, 35 % warm, 36 % cool, 9 % icy (1.7.10's
     * stack over 4 seeds, 1.21's land over 8). 1.21's own temperature bands have 11 % snowy and 23 % cool land, but the old cool list also has forest and
     * plains: with those borders the biomes of the cool list were far rarer than they had been, those of the hot and warm ones more common.
     */
    static int climate(long temperature) {
        if (temperature < -4800) return ICY;
        if (temperature < -500) return COOL;
        return temperature < 3100 ? WARM : HOT;
    }

    /** One old map over one world. */
    static final class Laid {
        /** Width of the squares it is read and kept in. */
        static final int TILE = 32;
        private static final int KEPT = 4096;
        private final String version;
        private final Layers layers;
        private final int cell;
        private final Cells cells;
        final Map<Integer, Drawn> biomes = new HashMap<>();
        private final Map<Long, int[]> tiles = new ConcurrentHashMap<>();
        private final Map<Long, Integer> climates = new ConcurrentHashMap<>();
        private volatile boolean failed;

        Laid(Source source, long seed, Cells modern) {
            version = source.version();
            cell = source.cell();
            cells = (x, z) -> {
                if (climates.size() > 1 << 16) climates.clear();
                return climates.computeIfAbsent(key(x, z), k -> modern.climate(x, z));
            };
            for (Drawn d : source.biomes()) biomes.putIfAbsent(d.id, d);
            layers = source.open(seed, cells);
        }

        /** The mod's biome of a place, or null. */
        Drawn at(int x, int z) {
            if (failed) return null;
            int tx = Math.floorDiv(x, TILE), tz = Math.floorDiv(z, TILE);
            int[] tile = tiles.get(key(tx, tz));
            if (tile == null) tile = read(tx, tz);
            return tile == null ? null : biomes.get(tile[Math.floorMod(x, TILE) + Math.floorMod(z, TILE) * TILE]);
        }

        /** The climate the map went by at a place. */
        int climate(int x, int z) {
            return cells.climate(Math.floorDiv(x, cell), Math.floorDiv(z, cell));
        }

        /** The layers keep their random numbers in fields, and a mod's layer may keep anything: one thread at a time. */
        private synchronized int[] read(int tx, int tz) {
            int[] tile = tiles.get(key(tx, tz));
            if (tile != null || failed) return tile;
            try {
                tile = java.util.Arrays.copyOf(layers.read(tx * TILE, tz * TILE, TILE, TILE), TILE * TILE); // the old games hand out pooled arrays
            } catch (RuntimeException | LinkageError e) {
                failed = true;
                LOG.error("The {} biome map failed at {} {}: its mods' biomes do not generate in new land", version, tx * TILE * 4, tz * TILE * 4, e);
                return null;
            }
            if (tiles.size() >= KEPT) tiles.clear();
            tiles.put(key(tx, tz), tile);
            return tile;
        }

        private static long key(int x, int z) {
            return (long) x << 32 | z & 0xFFFFFFFFL;
        }
    }

    enum Kind { STAYS, RIVER, SHORE, SLOPE, LAND }

    /**
     * What a place gets, or null when it keeps its biome.
     *
     * @param kind what the modern biome there is
     * @param climate the place's own climate
     */
    static ResourceKey<Biome> choose(List<Laid> maps, Kind kind, Climate.TargetPoint climate, int x, int z) {
        if (kind == Kind.STAYS) return null;
        for (Laid map : maps) {
            Drawn d = map.at(x, z);
            if (d == null) continue;
            if (kind == Kind.RIVER) return d.river;
            if (kind == Kind.SHORE) return d.shore;
            // a cell has one climate, the modern one changes inside it: next to each other yes, a snowy biome in the desert no
            if (Math.abs(climate(climate.temperature()) - map.climate(x, z)) > 1) continue;
            // the modern terrain does not follow the biome: a flat biome only where it is flat (#339), and the steep slopes for high ones
            if (d.relief == Relief.FLAT && !flat(climate) || d.relief == Relief.LOW && !low(climate) || kind == Kind.SLOPE && d.relief != Relief.HIGH) continue;
            return d.biome;
        }
        return null;
    }

    private static boolean flat(Climate.TargetPoint c) {
        return c.erosion() >= BiomePlacement.FLAT_EROSION_MIN && c.continentalness() >= BiomePlacement.FLAT_CONTINENTALNESS_MIN;
    }

    /**
     * Low ground for a swamp: flat land also near the coast, where the modern swamps are too (OverworldBiomeBuilder: near inland to far inland), and short of
     * the far inland the next erosion band as well. Its ground is as low (median height 66 to 68 on both) and rises 4 to 6 blocks over 32 instead of 3 to 4; far
     * inland it has hills. With the flat land alone old swamps had less than half of their share.
     */
    private static boolean low(Climate.TargetPoint c) {
        return c.continentalness() >= NEAR_INLAND
                && c.erosion() >= (c.continentalness() < FAR_INLAND ? ROLLING_EROSION_MIN : BiomePlacement.FLAT_EROSION_MIN);
    }

    /** Where 1.21's far inland begins, 0.3, and the erosion band below the flat one, -0.2225. */
    private static final long FAR_INLAND = 3000, ROLLING_EROSION_MIN = -2225;

    /** Where 1.21's near inland begins, -0.11. */
    private static final long NEAR_INLAND = -1100;

    /** {@code rounds}: the maps by how often they are asked; more than one of a version only with a {@code legacyBiomeFrequency} above 1. */
    private record World(MultiNoiseBiomeSource source, List<List<Laid>> rounds, double frequency, BiomeAreas areas, Map<ResourceKey<Biome>, Holder<Biome>> holders,
            Map<Holder<Biome>, Kind> kinds) {}

    /** The biome at a quart position: the old map's where it has a mod's biome that fits there, else {@code own}. */
    public static Holder<Biome> replace(MultiNoiseBiomeSource source, Holder<Biome> own, int x, int y, int z, Climate.Sampler sampler) {
        for (World w : worlds) {
            if (!CopiedBiomeSource.same(w.source, source)) continue;
            Kind kind = w.kinds.get(own);
            if (kind == null) w.kinds.put(own, kind = kindOf(own));
            if (kind == Kind.STAYS) return own;
            Climate.TargetPoint climate = null;
            for (int i = 0; i < w.rounds.size(); i++) {
                double chance = w.frequency - i;
                if (chance < 1 && BiomeAreas.fraction(BiomeAreas.mix(w.areas.at(x, z) ^ i)) >= chance) continue;
                List<Laid> maps = w.rounds.get(i);
                boolean any = false;
                for (Laid map : maps) any |= map.at(x, z) != null;
                if (!any) continue;
                if (climate == null) climate = sampler.sample(x, y, z);
                ResourceKey<Biome> biome = choose(maps, kind, climate, x, z);
                Holder<Biome> holder = biome == null ? null : w.holders.get(biome);
                if (holder != null) return holder;
            }
            return own;
        }
        return own;
    }

    private static Kind kindOf(Holder<Biome> own) {
        if (own.is(BiomeTags.IS_RIVER)) return Kind.RIVER;
        if (own.is(BiomeTags.IS_BEACH) || own.is(Biomes.STONY_SHORE)) return Kind.SHORE;
        if (own.is(BiomeTags.IS_OCEAN) || own.is(Biomes.MUSHROOM_FIELDS)
                || own.is(Tags.Biomes.IS_MOUNTAIN_PEAK) || own.is(Tags.Biomes.IS_UNDERGROUND) || own.is(Tags.Biomes.IS_CAVE)) return Kind.STAYS;
        return own.is(Tags.Biomes.IS_MOUNTAIN_SLOPE) ? Kind.SLOPE : Kind.LAND;
    }

    /** Whether a world of the running server has an old map. */
    public static boolean active() {
        return !worlds.isEmpty();
    }

    static void clear() {
        worlds = List.of();
    }

    /** Before the server's worlds are made, after TerraBlender has set up its regions. */
    static void bind(MinecraftServer server) {
        clear();
        double frequency = LegacyConfig.legacyBiomeFrequency();
        if (SOURCES.isEmpty() || frequency <= 0) return;
        try {
            Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
            Map<ResourceKey<Biome>, Holder<Biome>> holders = new HashMap<>();
            List<Source> sources = new ArrayList<>();
            for (Source s : SOURCES) {
                boolean some = false;
                for (Drawn d : s.biomes()) {
                    var holder = biomes.getHolder(d.biome);
                    if (holder.isEmpty()) continue;
                    holders.put(d.biome, holder.get());
                    if (d.river != null) biomes.getHolder(d.river).ifPresent(h -> holders.put(d.river, h));
                    if (d.shore != null) biomes.getHolder(d.shore).ifPresent(h -> holders.put(d.shore, h));
                    some = true;
                }
                if (some) sources.add(s);
            }
            if (sources.isEmpty()) return;
            long seed = server.getWorldData().worldGenOptions().seed();
            List<World> made = new ArrayList<>();
            for (LevelStem stem : server.registryAccess().registryOrThrow(Registries.LEVEL_STEM)) {
                if (!stem.type().is(BuiltinDimensionTypes.OVERWORLD) || !(stem.generator() instanceof NoiseBasedChunkGenerator generator)
                        || !(generator.getBiomeSource() instanceof MultiNoiseBiomeSource source)) continue;
                Climate.Sampler sampler = RandomState.create(generator.generatorSettings().value(), server.registryAccess().lookupOrThrow(Registries.NOISE), seed).sampler();
                List<List<Laid>> rounds = new ArrayList<>();
                for (int i = 0; i < frequency; i++) {
                    List<Laid> maps = new ArrayList<>();
                    for (Source s : sources) {
                        int cell = s.cell();
                        maps.add(new Laid(s, i == 0 ? seed : BiomeAreas.mix(seed + i), (x, z) -> {
                            Climate.TargetPoint c = sampler.sample(x * cell + cell / 2, 16, z * cell + cell / 2);
                            return climate(c.temperature());
                        }));
                    }
                    rounds.add(maps);
                }
                Set<Holder<Biome>> all = new LinkedHashSet<>(source.possibleBiomes());
                all.addAll(holders.values());
                Set<Holder<Biome>> fixed = java.util.Collections.unmodifiableSet(all);
                // trees, ores and structures only generate in biomes the source lists
                ((BiomeSourcePossibleBiomesAccessor) source).legacyconnector$setPossibleBiomes(() -> fixed);
                generator.refreshFeaturesPerStep();
                made.add(new World(source, rounds, frequency, new BiomeAreas(seed), holders, new ConcurrentHashMap<>()));
            }
            worlds = List.copyOf(made);
            LOG.info("Legacy biomes: {} biome(s) placed by the biome map of {} in {} dimension(s)", holders.size(), sources.stream().map(Source::version).toList(), made.size());
        } catch (RuntimeException | LinkageError e) {
            LOG.error("The old biome map could not be laid over the overworld; its mods' biomes do not generate in new land", e);
        }
    }
}
