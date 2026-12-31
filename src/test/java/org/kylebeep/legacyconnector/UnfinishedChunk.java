package org.kylebeep.legacyconnector;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.neoforged.neoforge.event.level.ChunkDataEvent;

/** A chunk that was saved before all its steps were done, as the game reads it: with the constructor and the event of {@code ChunkSerializer.read}. */
public final class UnfinishedChunk extends ServerChunkCache {
    private ChunkGenerator generator;

    private UnfinishedChunk() {
        super(null, null, null, null, null, null, 0, 0, false, null, null, null);
    }

    /** A server's level whose land this generator makes; null: the game's. */
    public static BlocksLevel level(ChunkGenerator generator) throws ReflectiveOperationException {
        var level = BlocksLevel.of(java.util.Map.of()).withServer();
        var source = Allocated.of(UnfinishedChunk.class);
        source.generator = generator;
        Allocated.set(level, BlocksLevel.class, "chunks", source);
        return level;
    }

    /** The event for chunk -2, 3 of the level, saved after {@code status} with a mod's note 7. */
    public static ChunkDataEvent.Load read(BlocksLevel level, ChunkStatus status) {
        var biomes = new MappedRegistry<Biome>(Registries.BIOME, Lifecycle.stable());
        Registry.register(biomes, Biomes.PLAINS, new Biome.BiomeBuilder().hasPrecipitation(true).temperature(.8F).downfall(.4F)
                .specialEffects(new BiomeSpecialEffects.Builder().fogColor(1).waterColor(1).waterFogColor(1).skyColor(1).build())
                .mobSpawnSettings(MobSpawnSettings.EMPTY).generationSettings(BiomeGenerationSettings.EMPTY).build());
        var chunk = new ProtoChunk(new ChunkPos(-2, 3), UpgradeData.EMPTY, level, biomes.freeze(), null);
        chunk.setPersistedStatus(status);
        var data = new CompoundTag();
        data.putInt("note", 7);
        return new ChunkDataEvent.Load(chunk, data, ChunkType.PROTOCHUNK);
    }

    @Override
    public ChunkGenerator getGenerator() {
        return generator;
    }

    @Override
    public boolean hasChunk(int x, int z) {
        return false;
    }
}
