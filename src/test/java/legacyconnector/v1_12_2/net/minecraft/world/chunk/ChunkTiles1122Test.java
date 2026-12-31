package legacyconnector.v1_12_2.net.minecraft.world.chunk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.ChunkViewAnchor;

/** {@code Chunk.getTileEntityMap} held every tile entity of the chunk, the game's chests too: a mod that moves blocks takes them out before it clears the block. */
class ChunkTiles1122Test {
    private static final net.minecraft.core.BlockPos CHEST = new net.minecraft.core.BlockPos(1, 64, 2), FURNACE = new net.minecraft.core.BlockPos(3, 64, 2);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** A chunk as the game has it with the mixin that is not applied here. */
    private static final class Anchored extends LevelChunk implements ChunkViewAnchor {
        private Object view;

        private Anchored() {
            super(null, null);
        }

        @Override public Object mcc$anchoredView() { return null; }
        @Override public void mcc$anchorView(Object view) {}
        @Override public Object mcc$anchoredView1122() { return view; }
        @Override public void mcc$anchorView1122(Object view) { this.view = view; }
    }

    private final Map<net.minecraft.core.BlockPos, BlockEntity> tiles = new HashMap<>();
    private final Map<BlockPos, TileEntity> put = new HashMap<>();
    private final World world = new World((LevelAccessor) null) {
        @Override
        public void setTileEntity(BlockPos pos, TileEntity te) {
            put.put(pos.toImmutable(), te);
        }
    };

    private LevelChunk loaded(BlocksLevel level) throws Exception {
        LevelChunk chunk = Allocated.of(Anchored.class);
        Allocated.set(chunk, ChunkAccess.class, "chunkPos", new net.minecraft.world.level.ChunkPos(0, 0));
        Allocated.set(chunk, ChunkAccess.class, "blockEntities", tiles);
        Allocated.set(chunk, ChunkAccess.class, "pendingBlockEntities", new HashMap<>());
        Allocated.set(chunk, ChunkAccess.class, "sections", new net.minecraft.world.level.chunk.LevelChunkSection[0]);
        Allocated.set(chunk, LevelChunk.class, "level", level);
        Allocated.set(chunk, LevelChunk.class, "tickersInLevel", new HashMap<>());
        Allocated.set(chunk, LevelChunk.class, "auxLightManager", new net.neoforged.neoforge.common.world.LevelChunkAuxiliaryLightManager(chunk));
        chunk.loaded = true;
        return chunk;
    }

    private Map<BlockPos, TileEntity> map() throws Exception {
        var chest = new ChestBlockEntity(CHEST, Blocks.CHEST.defaultBlockState());
        chest.setItem(4, new ItemStack(Items.DIAMOND, 7));
        tiles.put(CHEST, chest);
        tiles.put(FURNACE, new FurnaceBlockEntity(FURNACE, Blocks.FURNACE.defaultBlockState()));
        return Chunk.mcc$of(world, loaded(BlocksLevel.of(Map.of()))).getTileEntityMap();
    }

    @Test
    void theGamesOwnAreInIt() throws Exception {
        var map = map();
        assertEquals(2, map.size());
        BlockPos at = new BlockPos(1, 64, 2);
        assertTrue(map.containsKey(at));
        assertEquals(7, ((IInventory) map.get(at)).getStackInSlot(4).getCount());
        assertSame(map.get(at), map.get(at));
        assertNull(map.get(new BlockPos(1, 65, 2)));
    }

    @Test
    void oneTakenOutIsGoneFromTheChunkAndKeepsItsItems() throws Exception {
        var map = map();
        BlockEntity chest = tiles.get(CHEST);
        TileEntity taken = map.remove(new BlockPos(1, 64, 2));
        assertEquals(java.util.Set.of(FURNACE), tiles.keySet());
        assertTrue(chest.isRemoved());
        assertEquals(7, ((IInventory) taken).getStackInSlot(4).getCount());
    }

    @Test
    void aWalkThroughItTakesOut() throws Exception {
        var map = map();
        int seen = 0;
        for (var it = map.entrySet().iterator(); it.hasNext(); seen++) {
            if (it.next().getValue() instanceof TileEntityChest) it.remove();
        }
        assertEquals(2, seen);
        assertEquals(java.util.Set.of(FURNACE), tiles.keySet());
        for (var it = map.values().iterator(); it.hasNext();) {
            it.next();
            it.remove();
        }
        assertTrue(tiles.isEmpty());
        assertTrue(map.isEmpty());
    }

    @Test
    void onePutInGoesToTheWorld() throws Exception {
        var map = map();
        TileEntity tile = new TileEntityChest();
        BlockPos at = new BlockPos(5, 64, 2);
        tile.setPos(at);
        map.put(at, tile);
        assertEquals(Map.of(at, tile), put);
        map.clear();
        assertTrue(tiles.isEmpty());
    }

    /** The chunk of an event is the one the world answers. */
    @Test
    void aServersChunkIsOneObject() throws Exception {
        var level = BlocksLevel.of(Map.of());
        World here = new World(level) {}, other = new World(level) {};
        LevelChunk chunk = loaded(level);
        Chunk first = Chunk.mcc$of(here, chunk);
        assertSame(first, Chunk.mcc$of(here, chunk));
        assertSame(first.getTileEntityMap(), Chunk.mcc$of(here, chunk).getTileEntityMap());
        assertNotSame(first, Chunk.mcc$of(other, chunk));
        assertSame(other, Chunk.mcc$of(other, chunk).getWorld());
        assertSame(first, Chunk.mcc$of(here, chunk));
        assertNotSame(first, Chunk.mcc$of(here, loaded(level)));
    }
}
