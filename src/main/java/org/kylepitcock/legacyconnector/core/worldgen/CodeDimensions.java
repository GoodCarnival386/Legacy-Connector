package org.kylepitcock.legacyconnector.core.worldgen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import org.kylepitcock.legacyconnector.core.pack.GeneratedPack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dimension types and dimensions legacy mods make in code, written as data (any version; 1.18 made both data). Each version adds a {@link Source}
 * that fills two empty registries the way its mods register (1.16.5: the mods' mixins of {@code DimensionType.registerBuiltin} and {@code
 * defaultDimensions}, {@code v1_16_5/world/ModDimensions1165}); while the generated data pack is written every source runs once and what it
 * registered becomes {@code data/<ns>/dimension_type/<id>.json} ({@link DimensionType#DIRECT_CODEC}) and {@code data/<ns>/dimension/<id>.json}, the
 * generator encoded with {@link ChunkGenerator#CODEC} and {@link RegistryOps} over the registries the layer keeps for code registration (the
 * generator's own registered codec). A source that throws is logged; the others are still written. Thread: the pack writer's, once per pack.
 */
public final class CodeDimensions {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Dimensions");

    /** One version's dimension registrations. Registers into the two registries; {@code registries} holds biomes, noise settings and the rest. */
    public interface Source {
        void collect(MappedRegistry<DimensionType> types, MappedRegistry<LevelStem> stems, RegistryAccess registries);
    }

    private record Named(String label, Source source) {
    }

    private static final List<Named> SOURCES = new ArrayList<>();
    private static boolean installed;

    private CodeDimensions() {
    }

    /** Adds a version's source (label: for the log, e.g. "1.16.5"); the pack contributor is installed with the first. */
    public static synchronized void addSource(String label, Source source) {
        for (Named n : SOURCES) if (n.label.equals(label)) return;
        SOURCES.add(new Named(label, source));
        if (installed) return;
        installed = true;
        GeneratedPack.addContributor((type, out) -> {
            if (type == PackType.SERVER_DATA) files(out);
        });
    }

    private static synchronized List<Named> sources() {
        return List.copyOf(SOURCES);
    }

    static void files(Map<String, Supplier<byte[]>> out) {
        RegistryAccess registries;
        try {
            // the registries code registration of the 1.16 to 1.19 lines feeds (biomes, noise settings, ... of the generators)
            registries = org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.access();
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Legacy mods' dimensions are not written: no registries for their generators", e);
            return;
        }
        MappedRegistry<DimensionType> types = new MappedRegistry<>(Registries.DIMENSION_TYPE, Lifecycle.stable());
        MappedRegistry<LevelStem> stems = new MappedRegistry<>(Registries.LEVEL_STEM, Lifecycle.stable());
        for (Named n : sources()) {
            try {
                n.source.collect(types, stems, registries);
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("{} mods' dimension types or dimensions could not be made", n.label, e);
            }
        }
        write(out, types, stems, RegistryOps.create(JsonOps.INSTANCE, registries));
    }

    /** Registers {@code value} under {@code key} unless the key is taken (a source's registries are shared; the first wins). */
    public static <T> boolean register(MappedRegistry<T> registry, ResourceKey<T> key, T value) {
        if (registry.containsKey(key)) return false;
        registry.register(key, value, RegistrationInfo.BUILT_IN);
        return true;
    }

    /** Writes the types and stems (null: none); returns how many files. */
    public static int write(Map<String, Supplier<byte[]>> out, Registry<DimensionType> types, Registry<LevelStem> stems, RegistryOps<JsonElement> ops) {
        int files = 0;
        for (var e : types.entrySet()) {
            ResourceLocation id = e.getKey().location();
            var json = DimensionType.DIRECT_CODEC.encodeStart(ops, e.getValue());
            if (json.error().isPresent()) {
                LOG.warn("The dimension type {} cannot be written as data: {}", id, json.error().get().message());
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
                LOG.warn("The dimension {} names a dimension type that was not registered; it is not written", id);
                continue;
            }
            var generator = ChunkGenerator.CODEC.encodeStart(ops, stem.generator());
            if (generator.error().isPresent()) {
                LOG.warn("The generator of the dimension {} cannot be written as data: {}", id, generator.error().get().message());
                continue;
            }
            JsonObject json = new JsonObject();
            json.addProperty("type", type.toString());
            json.add("generator", generator.getOrThrow());
            put(out, "data/" + id.getNamespace() + "/dimension/" + id.getPath() + ".json", json);
            files++;
        }
        if (files > 0) LOG.info("{} dimension type(s) and dimension(s) of legacy mods written as data", files);
        return files;
    }

    private static void put(Map<String, Supplier<byte[]>> out, String path, JsonElement json) {
        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        out.put(path, () -> bytes);
    }
}
