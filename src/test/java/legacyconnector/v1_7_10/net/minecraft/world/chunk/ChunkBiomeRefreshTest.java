package legacyconnector.v1_7_10.net.minecraft.world.chunk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/** The biome array of a chunk view that is handed out again. */
class ChunkBiomeRefreshTest {
    @Test
    void takesOutsideChangesAndKeepsTheModsOwn() {
        byte[] read = {1, 1, 1, 1}, shown = {1, 7, 1, 7};
        byte[] now = {1, 1, 4, 5}; // changed past the layer since: the third and fourth column
        Chunk.mcc$refresh(shown, read, now);
        assertArrayEquals(new byte[] {1, 7, 4, 7}, shown, "the second and fourth are the mod's edits");
        assertArrayEquals(now, read, "so exactly those two differ and are written when the chunk is marked");
    }
}
