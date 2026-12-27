package legacyconnector.v1_12_2.net.minecraft.world.chunk;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A chunk made without blocks (the stand-in for an unloaded one) answers as one with an empty buffer, and gets a buffer once it is written to. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class ChunkWithoutBlocks1122Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Object buffer(Chunk chunk) throws Exception {
        var f = Chunk.class.getDeclaredField("primer");
        f.setAccessible(true);
        return f.get(chunk);
    }

    private static String answers(Chunk chunk) {
        var at = new BlockPos(5, 70, 9);
        return chunk.getBlockState(5, 70, 9).getBlock() + " " + chunk.getBlockState(5, 300, 9).getBlock() + " " + chunk.getHeightValue(5, 9) + " " + chunk.getLowestHeight()
                + " " + chunk.getTopFilledSegment() + " " + chunk.getPrecipitationHeight(at).getY();
    }

    @Test void readingNeedsNoBufferAndAnswersLikeAnEmptyOne() throws Exception {
        var chunk = new Chunk(null, 3, -4);
        var withBuffer = new Chunk(null, 3, -4);
        assertNotNull(withBuffer.mcc$primer());
        assertEquals(answers(withBuffer), answers(chunk));
        assertEquals(1, chunk.getHeightValue(5, 9)); // a stand-in's own answer; a generator's empty chunk says 0
        assertEquals(0, new Chunk(null, new ChunkPrimer(), 3, -4).getHeightValue(5, 9));
        assertNull(buffer(chunk));
    }

    @Test void aWrittenBlockIsReadBack() throws Exception {
        var chunk = new Chunk(null, 3, -4);
        var at = new BlockPos(3 * 16 + 5, 70, -4 * 16 + 9);
        var stone = legacyconnector.v1_12_2.net.minecraft.init.Blocks.STONE.getDefaultState();
        var before = chunk.getBlockState(at);
        assertSame(before, chunk.setBlockState(at, stone));
        assertSame(stone, chunk.getBlockState(at));
        assertNotNull(buffer(chunk));
        assertEquals(64, chunk.getTopFilledSegment());
        assertEquals(71, chunk.getPrecipitationHeight(at).getY());
    }

    @Test void aGeneratorThatAsksForTheBlocksGetsABuffer() {
        var chunk = new Chunk(null, 0, 0);
        assertNotNull(chunk.mcc$primer());
        assertSame(chunk.mcc$primer(), chunk.mcc$primer());
    }
}
