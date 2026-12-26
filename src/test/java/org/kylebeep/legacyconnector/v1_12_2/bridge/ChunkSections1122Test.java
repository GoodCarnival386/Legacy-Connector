package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.BitArray;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStatePaletteLinear;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** What a mod stores in a chunk's section array is part of the chunk (a large explosion swaps in carved copies of whole sections). */
class ChunkSections1122Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    /** A chunk whose blocks are a map. */
    private static final class Held extends Chunk {
        final Map<Integer, IBlockState> blocks = new HashMap<>();

        Held() {
            super(null, 0, 0);
        }

        static int at(int x, int y, int z) {
            return y << 8 | (z & 15) << 4 | x & 15;
        }

        @Override
        public IBlockState getBlockState(int x, int y, int z) {
            return blocks.getOrDefault(at(x, y, z), Blocks.AIR.getDefaultState());
        }

        @Override
        public IBlockState setBlockState(BlockPos p, IBlockState state) {
            if (state == Blocks.AIR.getDefaultState()) blocks.remove(at(p.getX(), p.getY(), p.getZ()));
            else blocks.put(at(p.getX(), p.getY(), p.getZ()), state);
            return null;
        }

        @Override
        public boolean isEmptyBetween(int from, int to) {
            return blocks.keySet().stream().noneMatch(k -> k >> 8 >= from && k >> 8 <= to);
        }
    }

    private final Held chunk = new Held();
    private final ChunkSections1122 sections = new ChunkSections1122(chunk, (bottom, s) -> {
        for (int i = 0; i < 4096; i++)
            chunk.setBlockState(new BlockPos(i & 15, bottom + (i >> 8), i >> 4 & 15), s == null ? Blocks.AIR.getDefaultState() : s.get(i & 15, i >> 8, i >> 4 & 15));
    });

    private ExtendedBlockStorage[] array() {
        sections.settle();
        sections.fill();
        return sections.array;
    }

    /** Field by field into an object made without a constructor, as mods copy a section. */
    private static ExtendedBlockStorage copyOf(ExtendedBlockStorage src) throws ReflectiveOperationException {
        BlockStateContainer from = ExtendedBlockStorage.mcc$get$data(src), to = Allocated.of(BlockStateContainer.class);
        int bits = BlockStateContainer.mcc$get$bits(from);
        assertEquals(4, bits);
        BlockStateContainer.mcc$set$bits(to, bits);
        BlockStatePaletteLinear fromPalette = (BlockStatePaletteLinear) BlockStateContainer.mcc$get$palette(from), palette = new BlockStatePaletteLinear(bits, to);
        System.arraycopy(fromPalette.states, 0, palette.states, 0, fromPalette.arraySize);
        palette.arraySize = fromPalette.arraySize;
        BlockStateContainer.mcc$set$palette(to, palette);
        BitArray storage = new BitArray(bits, 4096);
        long[] longs = BlockStateContainer.mcc$get$storage(from).getBackingLongArray();
        System.arraycopy(longs, 0, storage.getBackingLongArray(), 0, longs.length);
        BlockStateContainer.mcc$set$storage(to, storage);
        ExtendedBlockStorage dst = Allocated.of(ExtendedBlockStorage.class);
        ExtendedBlockStorage.mcc$set$data(dst, to);
        ExtendedBlockStorage.mcc$set$blockRefCount(dst, ExtendedBlockStorage.mcc$get$blockRefCount(src));
        return dst;
    }

    @Test
    void aNewSectionInAnEmptySlotIsTheChunks() {
        assertNull(array()[4]);
        ExtendedBlockStorage made = new ExtendedBlockStorage(64, true);
        array()[4] = made;
        made.set(1, 2, 3, Blocks.STONE.getDefaultState());
        assertSame(made, array()[4]);
        assertSame(Blocks.STONE.getDefaultState(), chunk.getBlockState(1, 66, 3));
        made.set(1, 3, 3, Blocks.STONE.getDefaultState()); // the mod goes on with the section it holds
        assertSame(Blocks.STONE.getDefaultState(), chunk.getBlockState(1, 67, 3));
    }

    @Test
    void aCarvedCopyReplacesTheSection() throws ReflectiveOperationException {
        for (int i = 0; i < 16; i++) chunk.setBlockState(new BlockPos(i, 70, 0), Blocks.STONE.getDefaultState());
        ExtendedBlockStorage before = array()[4];
        assertSame(before, array()[4], "compared by identity before the swap");
        chunk.setBlockState(new BlockPos(0, 71, 0), Blocks.DIRT.getDefaultState());
        ExtendedBlockStorage carved = copyOf(before);
        assertEquals(4, 71 >> 4);
        assertSame(Blocks.DIRT.getDefaultState(), carved.get(0, 7, 0));
        for (int i = 0; i < 16; i++) if (i != 5) carved.set(i, 6, 0, Blocks.AIR.getDefaultState());
        assertSame(Blocks.STONE.getDefaultState(), chunk.getBlockState(3, 70, 0), "a copy");
        sections.array[4] = carved;
        array();
        assertSame(Blocks.AIR.getDefaultState(), chunk.getBlockState(3, 70, 0));
        assertSame(Blocks.STONE.getDefaultState(), chunk.getBlockState(5, 70, 0));
        assertFalse(carved.isEmpty());
        carved.set(5, 6, 0, Blocks.AIR.getDefaultState());
        assertSame(Blocks.AIR.getDefaultState(), chunk.getBlockState(5, 70, 0));
    }

    @Test
    void aSlotSetToNullIsAir() {
        chunk.setBlockState(new BlockPos(0, 5, 0), Blocks.STONE.getDefaultState());
        array()[0] = null;
        assertNull(array()[0]);
        assertTrue(chunk.blocks.isEmpty());
        chunk.setBlockState(new BlockPos(0, 5, 0), Blocks.STONE.getDefaultState());
        assertSame(Blocks.STONE.getDefaultState(), array()[0].get(0, 5, 0));
    }

    @Test
    void anotherChunksSectionIsCopied() {
        Held other = new Held();
        other.setBlockState(new BlockPos(2, 20, 2), Blocks.STONE.getDefaultState());
        ExtendedBlockStorage theirs = new ExtendedBlockStorage(other, 16);
        array()[1] = theirs;
        array()[1].set(2, 4, 2, Blocks.DIRT.getDefaultState());
        assertSame(Blocks.DIRT.getDefaultState(), chunk.getBlockState(2, 20, 2));
        assertSame(Blocks.STONE.getDefaultState(), other.getBlockState(2, 20, 2));
    }

    @Test
    void aFullPaletteGrows() throws ReflectiveOperationException {
        BlockStateContainer c = Allocated.of(BlockStateContainer.class);
        BlockStateContainer.mcc$set$bits(c, 4);
        BlockStateContainer.mcc$set$palette(c, new BlockStatePaletteLinear(4, c));
        BlockStateContainer.mcc$set$storage(c, new BitArray(4, 4096));
        c.set(0, Blocks.AIR.getDefaultState());
        IBlockState[] states = new IBlockState[40];
        for (int i = 0; i < 40; i++) c.set(i + 1, states[i] = i < 16 ? Blocks.WOOL.getStateFromMeta(i) : i < 32 ? Blocks.CARPET.getStateFromMeta(i - 16) : Blocks.STAINED_GLASS.getStateFromMeta(i - 32));
        for (int i = 0; i < 40; i++) assertSame(states[i], c.get(i + 1));
        assertSame(Blocks.AIR.getDefaultState(), c.get(4000));
        assertEquals(6, BlockStateContainer.mcc$get$bits(c));
    }

    @Test
    void aStoreIsSeenAtOnce() {
        ExtendedBlockStorage[] held = array();
        org.kylebeep.legacyconnector.v1_7_10.bridge.ChunkSections.remember(held, i -> null, sections::settle);
        ExtendedBlockStorage made = new ExtendedBlockStorage(48, true);
        made.set(0, 0, 0, Blocks.STONE.getDefaultState());
        org.kylebeep.legacyconnector.v1_7_10.bridge.ChunkSections.store(held, 3, made);
        assertSame(Blocks.STONE.getDefaultState(), chunk.getBlockState(0, 48, 0));
    }
}
