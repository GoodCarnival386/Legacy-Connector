package legacyconnector.v1_12_2.net.minecraft.world.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod that asks the chunk provider for the nearest structure (Cyclic's ender eyes) gets the world's answer where the game's generator makes the land. */
class NearestStructure1122Test {
    static final BlockPos FROM = new BlockPos(1, 2, 3), FOUND = new BlockPos(40, 30, 20);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class AskedWorld extends World {
        String asked;

        AskedWorld() {
            super((net.minecraft.world.level.LevelAccessor) null);
        }

        @Override
        public BlockPos findNearestStructure(String name, BlockPos position, boolean findUnexplored) {
            asked = name + " " + (position == FROM) + " " + findUnexplored;
            return FOUND;
        }
    }

    private static <T> T bare(Class<T> type) throws ReflectiveOperationException {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return type.cast(((sun.misc.Unsafe) f.get(null)).allocateInstance(type));
    }

    @Test
    void theWorldAnswersWithoutAModsGenerator() throws ReflectiveOperationException {
        var world = bare(AskedWorld.class);
        assertSame(FOUND, bare(ChunkProviderServer.class).getNearestStructurePos(world, "Stronghold", FROM, true));
        assertEquals("Stronghold true true", world.asked);
        assertNull(bare(ChunkProviderServer.class).getNearestStructurePos(null, "Stronghold", FROM, true));
    }

    @Test
    void aModsGeneratorIsAskedFirst() throws ReflectiveOperationException {
        var own = new BlockPos(7, 8, 9);
        var generator = (IChunkGenerator) Proxy.newProxyInstance(IChunkGenerator.class.getClassLoader(), new Class<?>[] {IChunkGenerator.class},
                (p, method, args) -> method.getName().equals("getNearestStructurePos") ? own : null);
        var provider = bare(ChunkProviderServer.class);
        ChunkProviderServer.mcc$set$chunkGenerator(provider, generator);
        var world = bare(AskedWorld.class);
        assertSame(own, provider.getNearestStructurePos(world, "Stronghold", FROM, false));
        assertNull(world.asked);
    }
}
