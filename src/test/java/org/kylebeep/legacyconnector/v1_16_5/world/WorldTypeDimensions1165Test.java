package org.kylebeep.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonObject;
import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ForgeWorldType1165;
import org.kylebeep.legacyconnector.v1_20_1.migrate.SuperCalls;

/** A Forge 36/37 world type that makes the world settings itself (Biomes O' Plenty 1.16.5 and 1.17.1) keeps the dimensions it puts there. */
class WorldTypeDimensions1165Test {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("m", "own_nether");

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static ChunkGenerator flat(Registry<Biome> biomes) {
        return new FlatLevelSource(new FlatLevelGeneratorSettings(Optional.empty(), biomes.getHolderOrThrow(Biomes.PLAINS), List.of()));
    }

    private static class PlainType extends ForgeWorldType1165 {
        PlainType() {
            super((IBasicChunkGeneratorFactory) null);
        }

        @Override
        public ChunkGenerator createChunkGenerator(Registry<Biome> biomes, Registry<NoiseGeneratorSettings> settings, long seed, String options) {
            return flat(biomes);
        }
    }

    /** Biomes O' Plenty 1.17.1's way: the game's default dimensions, its nether registered over the game's when the config says so, its overworld in front. */
    private static final class OwnNether extends PlainType {
        private final boolean nether;
        private ChunkGenerator made;

        OwnNether(boolean nether) {
            this.nether = nether;
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public WorldGenSettings createSettings(RegistryAccess registries, long seed, boolean structures, boolean loot, String options) {
            var types = registries.registryOrThrow(Registries.DIMENSION_TYPE);
            var biomes = registries.registryOrThrow(Registries.BIOME);
            var noise = registries.registryOrThrow(Registries.NOISE_SETTINGS);
            MappedRegistry dimensions = DimensionTypes1165.defaultDimensions(types, biomes, noise, seed);
            if (nether) {
                made = flat(biomes);
                Generators1165.register(dimensions, (net.minecraft.resources.ResourceKey) LevelStem.NETHER,
                        new LevelStem(types.getHolderOrThrow(BuiltinDimensionTypes.NETHER), made), Lifecycle.stable());
            }
            return Generators1165.worldGenSettings(seed, structures, loot,
                    Generators1165.withOverworld(types, dimensions, createChunkGenerator(biomes, noise, seed, null)));
        }
    }

    @Test
    void theTypesOwnNetherIsInItsPreset() {
        Map<String, JsonObject> stems = WorldTypeDimensions1165.stems(ID, new OwnNether(true));
        assertEquals(Set.of("minecraft:the_nether"), stems.keySet(), "the end is the game's own");
        JsonObject nether = stems.get("minecraft:the_nether");
        assertEquals("minecraft:the_nether", nether.get("type").getAsString());
        assertEquals("{\"type\":\"legacyconnector:forge_world_type_1165\",\"world_type\":\"m:own_nether\",\"dimension\":\"minecraft:the_nether\"}",
                nether.get("generator").toString());
    }

    /** Biomes O' Plenty 1.16.5 names the type with 1.16's constant: a value without a name, which equals no registered type. */
    @Test
    void aTypeNamedByItsConstantIsFound() {
        ForgeWorldType1165 type = new PlainType() {
            @Override
            public WorldGenSettings createSettings(RegistryAccess registries, long seed, boolean structures, boolean loot, String options) {
                var biomes = registries.registryOrThrow(Registries.BIOME);
                MappedRegistry<LevelStem> dimensions = new MappedRegistry<>(Registries.LEVEL_STEM, Lifecycle.experimental());
                dimensions.register(LevelStem.NETHER, new LevelStem(Generators1165.dimensionType(() -> RegistrySuppliers1165.dimensionType("DEFAULT_NETHER")),
                        flat(biomes)), net.minecraft.core.RegistrationInfo.BUILT_IN);
                return Generators1165.worldGenSettings(seed, structures, loot, Generators1165.withOverworld(
                        registries.registryOrThrow(Registries.DIMENSION_TYPE), dimensions, flat(biomes)));
            }
        };
        Map<String, JsonObject> stems = WorldTypeDimensions1165.stems(ID, type);
        assertEquals(Set.of("minecraft:the_nether"), stems.keySet());
        assertEquals("minecraft:the_nether", stems.get("minecraft:the_nether").get("type").getAsString());
    }

    @Test
    void theGamesDimensionsStayTheGames() {
        assertEquals(Map.of(), WorldTypeDimensions1165.stems(ID, new OwnNether(false)), "the mod's config turned its nether off");
        assertEquals(Map.of(), WorldTypeDimensions1165.stems(ID, new PlainType()));
        // and not because its settings could not be made
        for (ForgeWorldType1165 type : List.of(new OwnNether(false), new PlainType())) {
            var made = type.createSettings(WorldTypeDimensions1165.beforeWorld(), 7L, true, false, "").dimensions().dimensions();
            assertEquals(Set.of(LevelStem.OVERWORLD, LevelStem.NETHER, LevelStem.END), Set.copyOf(made.keySet()));
            assertInstanceOf(FlatLevelSource.class, made.get(LevelStem.OVERWORLD).generator());
        }
    }

    @Test
    void theOverworldComesFromTheSettingsOfATypeThatMakesThem() {
        RegistryAccess registries = WorldTypeDimensions1165.beforeWorld();
        assertInstanceOf(FlatLevelSource.class, WorldTypeDimensions1165.overworld(ID, new OwnNether(true), registries, 7L));
        assertEquals(null, WorldTypeDimensions1165.overworld(ID, new PlainType(), registries, 7L));
    }

    /** A mod's settings class as the loader leaves it: its {@code super.isDebug()} is marked and goes to the helper. */
    private static final class OwnSettings extends WorldGenSettings {
        private final boolean own;
        private int asked;

        OwnSettings(WorldGenSettings of, boolean own) {
            super(of.options(), of.dimensions());
            this.own = own;
        }

        public boolean isDebug() {
            String key = "isDebug()Z", caller = OwnSettings.class.getName().replace('.', '/');
            if (SuperCalls.reentered(this, key, caller)) throw new AbstractMethodError("super.isDebug()");
            asked++;
            SuperCalls.enter(this, key, caller);
            try {
                return Levels1165.isDebug(this) || own;
            } finally {
                SuperCalls.exit();
            }
        }
    }

    @Test
    void aSettingsClassMayAskItsSuperClassWhetherItIsADebugWorld() {
        WorldGenSettings plain = new OwnNether(false).createSettings(WorldTypeDimensions1165.beforeWorld(), 7L, true, false, "");
        assertEquals(false, Levels1165.isDebug(plain));
        for (boolean own : new boolean[] {false, true}) {
            OwnSettings settings = new OwnSettings(plain, own);
            assertEquals(own, Levels1165.isDebug(settings));
            assertEquals(1, settings.asked);
        }
    }

    @Test
    void theNetherGeneratorIsTheTypes() {
        OwnNether type = new OwnNether(true);
        LevelStem stem = type.createSettings(WorldTypeDimensions1165.beforeWorld(), 7L, true, false, "").dimensions().dimensions().get(LevelStem.NETHER);
        assertSame(type.made, stem.generator());
    }
}
