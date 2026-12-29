package org.kylebeep.legacyconnector.v1_15_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.core.worldgen.CodeDimensionGenerator;
import org.kylebeep.legacyconnector.core.worldgen.LegacyWorldPresetPack;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelType1152;

/** A 1.13 to 1.15 mod's world type is a world preset, and its generators are the ones the type makes. */
class WorldTypes1152Test {
    private static HolderLookup.Provider lookup;
    private static LandType land;
    private static LegacyLevelType1152 plain, hidden;

    /** A mod's type, as Biomes O' Plenty writes it: its own land, the game's other dimensions. */
    static class LandType extends LegacyLevelType1152 {
        LegacyLevelType1152 seen;
        boolean fails, leaves;

        LandType() {
            super("lvtLand");
        }

        @Override
        public ChunkGenerator createChunkGenerator(Level level) {
            if (fails) throw new IllegalStateException("no land today");
            if (leaves) return super.createChunkGenerator(level);
            LegacyOverworldSourceSettings1152 settings = new LegacyOverworldSourceSettings1152(null);
            seen = settings.getGeneratorType();
            return new LegacyOverworldGenerator1152(null, new FixedBiomeSource(lookup.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)),
                    new LegacyOverworldSettings1152());
        }
    }

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        lookup = net.minecraft.data.registries.VanillaRegistries.createLookup();
        land = new LandType();
        plain = new LegacyLevelType1152("lvtPlain");
        hidden = new LegacyLevelType1152("lvtHidden").setSelectableByUser(false);
    }

    private static JsonObject file(Map<String, Supplier<byte[]>> out, String path) {
        assertTrue(out.containsKey(path), path + " in " + out.keySet());
        return JsonParser.parseString(new String(out.get(path).get(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static JsonObject generator(JsonObject preset, String dimension) {
        return preset.getAsJsonObject("dimensions").getAsJsonObject(dimension).getAsJsonObject("generator");
    }

    @Test
    void theTypeIsAWorldPresetThatAsksItInEveryDimension() {
        Map<String, Supplier<byte[]>> out = new LinkedHashMap<>();
        LegacyWorldPresetPack.contribute(out, WorldTypes1152.presets());
        JsonObject preset = file(out, "data/legacyconnector/worldgen/world_preset/lvtland.json");
        for (String dimension : List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end")) {
            JsonObject g = generator(preset, dimension);
            assertEquals("legacyconnector:code_dimension", g.get("type").getAsString());
            CodeDimensionGenerator read = CodeDimensionGenerator.CODEC.codec().parse(JsonOps.INSTANCE, g).getOrThrow();
            assertEquals(dimension, read.dimension().toString());
            assertSame(land, WorldTypes1152.of(read), "a world with this generator is of the type");
        }
        String listed = file(out, "data/minecraft/tags/worldgen/world_preset/normal.json").toString();
        assertTrue(listed.contains("legacyconnector:lvtland"), listed);
        assertFalse(listed.contains("lvthidden"), listed);
        // a type without a generator of its own made the normal world
        JsonObject normal = file(out, "data/legacyconnector/worldgen/world_preset/lvtplain.json");
        assertEquals("minecraft:noise", generator(normal, "minecraft:overworld").get("type").getAsString());
        assertEquals("minecraft:noise", generator(normal, "minecraft:the_nether").get("type").getAsString());
        assertEquals("legacyconnector:lvtland", WorldTypes1152.preset(land).location().toString());
        assertNull(WorldTypes1152.preset(hidden));
        assertNull(WorldTypes1152.preset(LegacyLevelType1152.NORMAL));
    }

    @Test
    void theTypeMakesTheGeneratorAndIsKnownMeanwhile() {
        WorldTypes1152 source = source();
        assertInstanceOf(LegacyOverworldGenerator1152.class, source.ask(null, LevelStem.OVERWORLD.location()));
        assertSame(land, land.seen, "the settings the mod reads name its type while the world is made");
        assertNull(WorldTypes1152.making());
        land.fails = true;
        try {
            assertNull(source.ask(null, LevelStem.OVERWORLD.location()), "logged, the game's generator is taken");
        } finally {
            land.fails = false;
        }
        assertNull(WorldTypes1152.making());
    }

    /** The generator is made again while its level is there (the world is left, the data packs are read again): a type's {@code super} call names no generator. */
    @Test
    void aDimensionLeftToTheGameIsNeverItsOwnGenerator() throws ReflectiveOperationException {
        CodeDimensionGenerator own = new CodeDimensionGenerator("world type of the test", LevelStem.END.location());
        ServerLevel level = Allocated.withGenerator(own);
        assertSame(own, plain.createChunkGenerator(level), "a mod that asks at another time gets the level's");
        land.leaves = true;
        try {
            assertNull(source().ask(level, LevelStem.END.location()), "left to the game");
        } finally {
            land.leaves = false;
        }
        assertSame(own, plain.createChunkGenerator(level));
    }

    private static WorldTypes1152 source() {
        try {
            var types = WorldTypes1152.class.getDeclaredField("TYPES");
            types.setAccessible(true);
            return (WorldTypes1152) ((Map<?, ?>) types.get(null)).get(WorldTypes1152.preset(land).location());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void aDimensionTheTypeLeavesAloneIsTheGames() {
        var registries = net.minecraft.data.registries.VanillaRegistries.createLookup();
        assertTrue(((NoiseBasedChunkGenerator) WorldTypes1152.ofTheGame(LevelStem.OVERWORLD.location(), registries)).stable(NoiseGeneratorSettings.OVERWORLD));
        assertTrue(((NoiseBasedChunkGenerator) WorldTypes1152.ofTheGame(LevelStem.NETHER.location(), registries)).stable(NoiseGeneratorSettings.NETHER));
        assertTrue(((NoiseBasedChunkGenerator) WorldTypes1152.ofTheGame(LevelStem.END.location(), registries)).stable(NoiseGeneratorSettings.END));
    }

    @Test
    void aServerNamesTheTypeByItsBareName() {
        LegacyWorldPresetPack.contribute(new LinkedHashMap<>(), WorldTypes1152.presets());
        assertEquals("legacyconnector:lvtland", WorldTypes1152.levelType("lvtLand"));
        assertEquals("legacyconnector:lvtland", WorldTypes1152.levelType("LVTLAND"));
        assertEquals("minecraft:flat", WorldTypes1152.levelType("minecraft:flat"));
        assertEquals("flat", WorldTypes1152.levelType("flat"));
        assertEquals("nobody", WorldTypes1152.levelType("nobody"));
    }
}
