package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.kylepitcock.legacyconnector.core.worldgen.BiomePlacement;

/**
 * Forge 36's {@code BiomeManager}: a mod adds its overworld biome to a climate type's list with a weight ({@code addBiome}). Forge 37 removed it (1.18
 * biomes are placed by climate parameters). The entries go to the layer's legacy biome placement ({@link BiomePlacement}), each modelled on a vanilla
 * biome of its type, as the 1.7.10 and 1.12.2 biome lists are. Forge's own vanilla entries are not listed ({@code getBiomes} returns what mods added).
 */
public final class BiomeManager1165 {
    public enum BiomeType {
        DESERT, DESERT_LEGACY, WARM, COOL, ICY;

        /** The vanilla biome a mod biome of this type shares climate points with. */
        ResourceKey<Biome> analog() {
            return switch (this) {
                case DESERT, DESERT_LEGACY -> Biomes.DESERT;
                case WARM -> Biomes.PLAINS;
                case COOL -> Biomes.TAIGA;
                case ICY -> Biomes.SNOWY_PLAINS;
            };
        }
    }

    public static class BiomeEntry {
        private ResourceKey<Biome> key;
        /** 1.15's entry held the biome object (a key since 1.16). */
        public final Biome biome;
        /** {@code WeightedRandom.Item.weight}. */
        public final int weight;

        public BiomeEntry(ResourceKey<Biome> key, int weight) {
            this.key = key;
            this.biome = null;
            this.weight = weight;
        }

        /** Forge 31's {@code new BiomeEntry(biome, weight)}: the biome's key is asked when needed (a mod may list its biome before registering it). */
        public BiomeEntry(Biome biome, int weight) {
            this.biome = biome;
            this.weight = weight;
        }

        public ResourceKey<Biome> getKey() {
            if (key == null && biome != null) {
                var id = org.kylepitcock.legacyconnector.v1_19_2.migrate.WorldgenData1192.idOf(Registries.BIOME, biome);
                if (id == null) id = org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.vanillaName(biome);
                if (id != null) key = ResourceKey.create(Registries.BIOME, id);
            }
            return key;
        }

        public int getWeight() {
            return weight;
        }
    }

    private static final Map<BiomeType, List<BiomeEntry>> BIOMES = new EnumMap<>(BiomeType.class);
    private static final List<ResourceKey<Biome>> ADDITIONAL = new ArrayList<>();
    private static boolean installed;

    private BiomeManager1165() {}

    public static synchronized boolean addBiome(BiomeType type, BiomeEntry entry) {
        if (type == null || entry == null || entry.getKey() == null && entry.biome == null) return false;
        BIOMES.computeIfAbsent(type, t -> new ArrayList<>()).add(entry);
        if (!installed) {
            installed = true;
            BiomePlacement.setEntries(BiomeManager1165::entries);
        }
        return true;
    }

    public static synchronized boolean removeBiome(BiomeType type, BiomeEntry entry) {
        List<BiomeEntry> list = BIOMES.get(type);
        return list != null && list.removeIf(e -> e == entry || e.getKey() != null && e.getKey().equals(entry.getKey()));
    }

    public static synchronized ImmutableList<BiomeEntry> getBiomes(BiomeType type) {
        List<BiomeEntry> list = BIOMES.get(type);
        return list == null ? ImmutableList.of() : ImmutableList.copyOf(list);
    }

    public static synchronized void addAdditionalOverworldBiomes(ResourceKey<Biome> biome) {
        if (biome != null && !ADDITIONAL.contains(biome)) ADDITIONAL.add(biome);
    }

    public static synchronized List<ResourceKey<Biome>> getAdditionalOverworldBiomes() {
        return ImmutableList.copyOf(ADDITIONAL);
    }

    /** Forge 31's {@code addSpawnBiome(biome)}: 1.21.1 picks the world spawn by climate, not from a biome list. */
    public static void addSpawnBiome(Biome biome) {}

    /** Forge 31's {@code removeSpawnBiome(biome)}, see {@link #addSpawnBiome}. */
    public static void removeSpawnBiome(Biome biome) {}

    public static synchronized boolean isTypeListModded(BiomeType type) {
        List<BiomeEntry> list = BIOMES.get(type);
        return list != null && !list.isEmpty();
    }

    private static synchronized List<BiomePlacement.Entry> entries() {
        List<BiomePlacement.Entry> out = new ArrayList<>();
        for (Map.Entry<BiomeType, List<BiomeEntry>> e : BIOMES.entrySet()) {
            for (BiomeEntry b : e.getValue()) {
                if (b.weight > 0 && b.getKey() != null && b.getKey().isFor(Registries.BIOME)) out.add(new BiomePlacement.Entry(b.getKey(), e.getKey().analog(), b.weight)
                        .withHill(org.kylepitcock.legacyconnector.v1_16_5.newbiome.HillVariants1165.of(b.getKey())));
            }
        }
        return out;
    }
}
