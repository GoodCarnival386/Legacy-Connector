package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.kylepitcock.legacyconnector.core.pack.GeneratedPack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dimension types and dimensions 1.16 mods added in code, as data. 1.16 built the game's dimension types in {@code DimensionType.registerBuiltin} and its
 * default dimensions in {@code DimensionType.defaultDimensions}; mods mixed into both (1.16 AE2: its spatial storage type and dimension). 1.18 made both
 * data, so those mixins move onto the layer's stand-ins of the two methods ({@link DimensionTypes1165}, mixin-targets C rows), and while the generated
 * data pack is written the layer calls them once, with an empty registry of types and an empty one of dimensions: what the mods' handlers register
 * becomes {@code data/<ns>/dimension_type/<id>.json} and {@code data/<ns>/dimension/<id>.json}, the generator written with its own codec (the codec the
 * mod registered for its generator type). Biomes and noise settings are the registries the layer keeps for code registration; 1.16 passed the world
 * seed, which a data file cannot hold (0 here). A handler that throws is logged; the others are still written.
 */
public final class ModDimensions1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");
    private static boolean installed;

    private ModDimensions1165() {}

    public static synchronized void install() {
        if (installed) return;
        installed = true;
        GeneratedPack.addContributor((type, out) -> {
            if (type == PackType.SERVER_DATA) files(out);
        });
    }

    static void files(Map<String, Supplier<byte[]>> out) {
        // only with hosted 1.16 mods (no 1.16 mod, no mixin of the 1.16 methods)
        if (!org.kylepitcock.legacyconnector.core.flags.Flags.FORGE1201_SOURCES.get("").contains("=1.16.5")) return;
        MappedRegistry<DimensionType> types = new MappedRegistry<>(Registries.DIMENSION_TYPE, Lifecycle.stable());
        try {
            DimensionTypes1165.registerBuiltin(new RegistryAccess.ImmutableRegistryAccess(List.of(types)));
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("A 1.16 mod's dimension types could not be made", e);
        }
        RegistryAccess builtin;
        try {
            builtin = org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.access();
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("1.16 mods' dimensions are not written: no registries for their generators", e);
            return;
        }
        MappedRegistry<LevelStem> stems;
        DimensionTypes1165.COLLECTING.set(true);
        try {
            Registry<Biome> biomes = builtin.registryOrThrow(Registries.BIOME);
            Registry<NoiseGeneratorSettings> settings = builtin.registryOrThrow(Registries.NOISE_SETTINGS);
            stems = DimensionTypes1165.defaultDimensions(types, biomes, settings, 0L);
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("A 1.16 mod's dimensions could not be made", e);
            stems = null;
        } finally {
            DimensionTypes1165.COLLECTING.remove();
        }
        write(out, types, stems, RegistryOps.create(JsonOps.INSTANCE, builtin));
    }

    /** Writes the recorded types and stems (null: none); returns how many files. */
    static int write(Map<String, Supplier<byte[]>> out, Registry<DimensionType> types, Registry<LevelStem> stems, RegistryOps<JsonElement> ops) {
        int files = 0;
        for (var e : types.entrySet()) {
            ResourceLocation id = e.getKey().location();
            var json = DimensionType.DIRECT_CODEC.encodeStart(ops, e.getValue());
            if (json.error().isPresent()) {
                LOG.warn("The 1.16 dimension type {} cannot be written as data: {}", id, json.error().get().message());
                continue;
            }
            put(out, "data/" + id.getNamespace() + "/dimension_type/" + id.getPath() + ".json", json.getOrThrow());
            files++;
        }
        if (stems == null) return files;
        for (var e : stems.entrySet()) {
            ResourceLocation id = e.getKey().location();
            LevelStem stem = e.getValue();
            ResourceLocation type = stem.type().unwrapKey().map(ResourceKey::location).orElseGet(() -> types.getKey(stem.type().value()));
            if (type == null) {
                LOG.warn("The 1.16 dimension {} names a dimension type that was not registered; it is not written", id);
                continue;
            }
            var generator = ChunkGenerator.CODEC.encodeStart(ops, stem.generator());
            if (generator.error().isPresent()) {
                LOG.warn("The generator of the 1.16 dimension {} cannot be written as data: {}", id, generator.error().get().message());
                continue;
            }
            JsonObject json = new JsonObject();
            json.addProperty("type", type.toString());
            json.add("generator", generator.getOrThrow());
            put(out, "data/" + id.getNamespace() + "/dimension/" + id.getPath() + ".json", json);
            files++;
        }
        if (files > 0) LOG.info("{} dimension type(s) and dimension(s) of 1.16 mods written as data", files);
        return files;
    }

    private static void put(Map<String, Supplier<byte[]>> out, String path, JsonElement json) {
        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        out.put(path, () -> bytes);
    }
}
