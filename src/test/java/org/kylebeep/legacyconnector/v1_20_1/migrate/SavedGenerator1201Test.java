package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A world whose generator is a mod's own, saved and read again. A world's settings are written as one piece: a single generator the registry does not find
 * leaves the seed and every dimension out of level.dat, and such a world does not open.
 */
class SavedGenerator1201Test {
    private static HolderLookup.Provider vanilla;

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        vanilla = net.minecraft.data.registries.VanillaRegistries.createLookup();
    }

    /** As the loader leaves a mod's generator: its {@code codec()} answered a Codec, the bridge makes that a map codec. */
    private static final class Relief extends FlatLevelSource {
        /** Written with an encoder and a decoder of its own: a codec that is no map codec. */
        static final Codec<Relief> CODEC = new Codec<>() {
            @Override
            public <T> DataResult<T> encode(Relief relief, DynamicOps<T> ops, T prefix) {
                return ops.mergeToMap(prefix, ops.createString("height"), ops.createInt(relief.height));
            }

            @Override
            public <T> DataResult<com.mojang.datafixers.util.Pair<Relief, T>> decode(DynamicOps<T> ops, T input) {
                return new Dynamic<>(ops, input).get("height").asNumber().map(n -> com.mojang.datafixers.util.Pair.of(new Relief(n.intValue()), input));
            }
        };

        final int height;

        Relief(int height) {
            super(new FlatLevelGeneratorSettings(Optional.empty(), plains(), List.of()));
            this.height = height;
        }

        private static Holder<Biome> plains() {
            return vanilla.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        }

        @Override
        @SuppressWarnings("unchecked")
        protected MapCodec<? extends ChunkGenerator> codec() {
            return (MapCodec<? extends ChunkGenerator>) EntityCompat.toMapCodec(CODEC);
        }
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void aWorldWithAModsGeneratorIsReadAsItWasSaved() {
        MiscCompat.registerLate((net.minecraft.core.Registry) BuiltInRegistries.CHUNK_GENERATOR, "savedgeneratortest:relief", Relief.CODEC);
        var type = vanilla.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(BuiltinDimensionTypes.OVERWORLD);
        DynamicOps<Tag> ops = vanilla.createSerializationContext(NbtOps.INSTANCE);

        Tag saved = WorldGenSettings.encode(ops, new WorldOptions(42L, true, false), new WorldDimensions(Map.of(LevelStem.OVERWORLD, new LevelStem(type, new Relief(77)))))
                .getOrThrow();

        WorldGenSettings read = WorldGenSettings.CODEC.parse(ops, saved).getOrThrow();
        assertEquals(42L, read.options().seed());
        assertEquals(77, assertInstanceOf(Relief.class, read.dimensions().overworld()).height);
    }
}
