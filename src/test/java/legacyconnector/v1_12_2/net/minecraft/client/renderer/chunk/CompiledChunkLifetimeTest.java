package legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import org.junit.jupiter.api.Test;

class CompiledChunkLifetimeTest {
    @Test
    void onlyRealCompileResultsCanKeepTileEntities() {
        var tile = new TileEntity() {};
        assertThrows(UnsupportedOperationException.class, () -> CompiledChunk.DUMMY.addTileEntity(tile));
        assertThrows(UnsupportedOperationException.class, () -> CompiledChunk.DUMMY.getTileEntities().add(tile));
        assertTrue(CompiledChunk.DUMMY.getTileEntities().isEmpty());

        var compiled = new CompiledChunk();
        compiled.addTileEntity(tile);
        assertSame(tile, compiled.getTileEntities().getFirst());
    }
}