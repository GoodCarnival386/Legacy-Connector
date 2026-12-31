package org.kylebeep.legacyconnector.core.worldgen;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;

/** The mark of a mod's land, which only a running game registers, and a level to ask for spawns in. */
public final class OwnLandForTests {
    private OwnLandForTests() {}

    public static synchronized void register() {
        if (OwnLand.type != null) return;
        ((MappedRegistry<?>) NeoForgeRegistries.ATTACHMENT_TYPES).unfreeze();
        AttachmentType<Boolean> type = Registry.register(NeoForgeRegistries.ATTACHMENT_TYPES, ResourceLocation.fromNamespaceAndPath("legacyconnector", "own_land"), OwnLand.newType());
        OwnLand.type = () -> type;
    }

    public static boolean marked(ChunkAccess chunk) {
        return chunk.hasData(OwnLand.type);
    }

    /** Some biome that says nothing. */
    public static Holder<net.minecraft.world.level.biome.Biome> biome() throws ReflectiveOperationException {
        return Holder.direct(Allocated.of(net.minecraft.world.level.biome.Biome.class));
    }

    /** A Nether of {@code generator}; its one chunk is the game's until {@link OwnLand#made} is told of it. */
    public static BlocksLevel nether(ChunkGenerator generator) throws ReflectiveOperationException {
        register();
        var level = BlocksLevel.of(java.util.Map.of()).withServer();
        Allocated.set(level, Level.class, "dimension", Level.NETHER);
        var biome = biome();
        Allocated.set(level, Level.class, "biomeManager", new BiomeManager((x, y, z) -> biome, 0));
        level.generator = generator;
        return level;
    }

    /** The spawner's question for monsters, answered by the game with blazes. */
    public static LevelEvent.PotentialSpawns blazes(BlocksLevel level) {
        return new LevelEvent.PotentialSpawns(level, MobCategory.MONSTER, new BlockPos(3, 60, 3),
                WeightedRandomList.create(List.of(new SpawnerData(EntityType.BLAZE, 10, 2, 3))));
    }
}
