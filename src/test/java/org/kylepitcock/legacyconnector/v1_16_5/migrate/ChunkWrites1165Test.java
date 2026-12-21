package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ChunkWrites1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aChunkStillFillingItsTerrainIsNotWritten() {
        MappedRegistry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, com.mojang.serialization.Lifecycle.stable());
        net.minecraft.core.Registry.register(biomes, net.minecraft.world.level.biome.Biomes.PLAINS,
                net.minecraft.data.registries.VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME)
                        .getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).value());
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(0, 0), UpgradeData.EMPTY, LevelHeightAccessor.create(0, 256), biomes, null);
        BlockPos pos = new BlockPos(3, 70, 3);
        chunk.setPersistedStatus(ChunkStatus.BIOMES);
        assertNull(ChunkWrites1165.setBlockState(chunk, pos, Blocks.STONE.defaultBlockState(), false));
        assertEquals(Blocks.AIR, chunk.getBlockState(pos).getBlock(), "left out before the noise step");
        chunk.setPersistedStatus(ChunkStatus.NOISE);
        ChunkWrites1165.setBlockState(chunk, pos, Blocks.STONE.defaultBlockState(), false);
        assertEquals(Blocks.STONE, chunk.getBlockState(pos).getBlock(), "written once the terrain is there");
    }
}
