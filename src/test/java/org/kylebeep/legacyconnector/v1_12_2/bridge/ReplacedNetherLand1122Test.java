package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressStructure;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.OwnLand;
import org.kylebeep.legacyconnector.core.worldgen.OwnLandForTests;
import org.kylebeep.legacyconnector.v1_12_2.dimension.LegacyBiomeSource1122;
import org.kylebeep.legacyconnector.v1_12_2.dimension.LegacyChunkGenerator1122;

/** A mod's Nether stands beside the game's in a world that had one: the game's land keeps its mobs, the mod's plans no fortress nobody builds. */
class ReplacedNetherLand1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.entities();
        OwnLandForTests.register();
    }

    private static LegacyChunkGenerator1122 generator(int dimension, Holder<Biome> biome) {
        return new LegacyChunkGenerator1122(dimension, new LegacyBiomeSource1122(dimension, HolderSet.direct(List.of(biome))));
    }

    /** A mod's generator that names no mob at all. */
    private static LegacyChunkGenerator1122 empty() throws ReflectiveOperationException {
        var generator = generator(-1, OwnLandForTests.biome());
        Allocated.set(generator, LegacyChunkGenerator1122.class, "legacy", Proxy.newProxyInstance(IChunkGenerator.class.getClassLoader(), new Class<?>[] {IChunkGenerator.class},
                (self, method, args) -> method.getName().equals("hashCode") ? (Object) 1 : null));
        return generator;
    }

    @Test
    void theGamesLandKeepsItsMobs() throws Exception {
        var level = OwnLandForTests.nether(empty());
        var asked = OwnLandForTests.blazes(level);
        ProviderSpawns1122.ofTheGenerator(asked);
        assertEquals(1, asked.getSpawnerDataList().size(), "the blazes of an old fortress");
        assertSame(EntityType.BLAZE, asked.getSpawnerDataList().get(0).type);
    }

    @Test
    void theModsLandHasTheModsMobs() throws Exception {
        var level = OwnLandForTests.nether(empty());
        OwnLand.made(level.getChunkSource().getChunkNow(0, 0), -1);
        var asked = OwnLandForTests.blazes(level);
        ProviderSpawns1122.ofTheGenerator(asked);
        assertTrue(asked.getSpawnerDataList().isEmpty(), "the mod names none");
    }

    /** No other dimension has land of the game beside the mod's. */
    @Test
    void anotherDimensionNeedsNoMark() throws Exception {
        var level = OwnLandForTests.nether(empty());
        Allocated.set(level, net.minecraft.world.level.Level.class, "dimension", net.minecraft.world.level.Level.END);
        assertFalse(OwnLand.isTheGames(level, BlockPos.ZERO));
    }

    @Test
    void aNewChunkIsMarked() throws Exception {
        for (int dimension : new int[] {-1, 7}) {
            var generator = generator(dimension, OwnLandForTests.biome());
            Allocated.set(generator, LegacyChunkGenerator1122.class, "failed", true); // no mod is there: the land stays empty
            var chunk = Allocated.of(ProtoChunk.class);
            Allocated.set(chunk, net.minecraft.world.level.chunk.ChunkAccess.class, "chunkPos", new net.minecraft.world.level.ChunkPos(0, 0));
            assertSame(chunk, generator.fillFromNoise(null, null, null, chunk).join());
            assertEquals(dimension == -1, OwnLandForTests.marked(chunk), "dimension " + dimension);
        }
    }

    @Test
    void noModernStructureIsPlannedThere() throws Exception {
        var biome = OwnLandForTests.biome();
        var fortress = new NetherFortressStructure(new Structure.StructureSettings(HolderSet.direct(List.of(biome)), Map.of(), GenerationStep.Decoration.UNDERGROUND_DECORATION, TerrainAdjustment.NONE));
        var sets = new MappedRegistry<>(Registries.STRUCTURE_SET, Lifecycle.stable());
        sets.register(ResourceKey.create(Registries.STRUCTURE_SET, ResourceLocation.withDefaultNamespace("fortresses")),
                new StructureSet(Holder.direct(fortress), new RandomSpreadStructurePlacement(27, 4, RandomSpreadType.LINEAR, 30084232)), RegistrationInfo.BUILT_IN);
        assertEquals(1, generator(7, biome).createState(sets.asLookup(), null, 1L).possibleStructureSets().size(), "a dimension of the mod's own");
        assertEquals(0, generator(-1, biome).createState(sets.asLookup(), null, 1L).possibleStructureSets().size(), "the Nether");
    }
}
