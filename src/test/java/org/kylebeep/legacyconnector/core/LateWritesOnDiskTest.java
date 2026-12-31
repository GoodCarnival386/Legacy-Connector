package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.ScheduledTick;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.NumberTablesReset;
import org.kylebeep.legacyconnector.ReadChunk;
import org.kylebeep.legacyconnector.SavedLand;

/** A chunk that never came into the world, saved with what an old mod's tick put there: written and read by the game's own code, all else is as it was on the disk. */
@ExtendWith(NumberTablesReset.class)
class LateWritesOnDiskTest {
    private static final int X = ReadChunk.X * 16, Z = ReadChunk.Z * 16;
    private static final BlockPos ORE = new BlockPos(X + 3, 30, Z + 5), CHEST = new BlockPos(X + 8, 20, Z + 8), OLD_CHEST = new BlockPos(X + 1, 41, Z + 1);

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    private BlocksLevel level;
    private ReadChunk chunks;
    private World world;
    /** What the disk has. */
    private CompoundTag disk;

    @BeforeEach
    void anOldChunk() throws Exception {
        level = SavedLand.level();
        chunks = ReadChunk.of(level);
        world = World.mcc$wrap(level);
        disk = land();
    }

    /** Stone up to 40, a filled chest, block and liquid ticks, places to look at once loaded, notes of an upgrade, blending with older land and a structure next door. */
    private CompoundTag land() {
        var blockTicks = new LevelChunkTicks<Block>();
        var fluidTicks = new LevelChunkTicks<Fluid>();
        var upgrade = new CompoundTag();
        upgrade.putByte("Sides", (byte) 5);
        var chunk = new LevelChunk(level, new ChunkPos(ReadChunk.X, ReadChunk.Z), new UpgradeData(upgrade, level), blockTicks, fluidTicks, 1234L, null, null, null);
        for (BlockPos p : BlockPos.betweenClosed(X, level.getMinBuildHeight(), Z, X + 15, 40, Z + 15)) section(chunk, p, Blocks.STONE.defaultBlockState());
        section(chunk, OLD_CHEST, Blocks.CHEST.defaultBlockState());
        var chest = new ChestBlockEntity(OLD_CHEST, Blocks.CHEST.defaultBlockState());
        chest.setItem(4, new ItemStack(Items.DIAMOND, 3));
        chunk.setBlockEntity(chest);
        Heightmap.primeHeightmaps(chunk, java.util.EnumSet.of(Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE));
        blockTicks.schedule(new ScheduledTick<>(Blocks.STONE, new BlockPos(X + 4, 40, Z), 7L, 1L));
        fluidTicks.schedule(new ScheduledTick<>(Fluids.WATER, new BlockPos(X + 5, 40, Z), 9L, 2L));
        chunk.addPackedPostProcess(net.minecraft.world.level.chunk.ProtoChunk.packOffsetCoordinates(new BlockPos(X + 6, 40, Z)), chunk.getSectionIndex(40));
        chunk.addReferenceForStructure(SavedLand.structure(level), ChunkPos.asLong(ReadChunk.X + 1, ReadChunk.Z));
        chunk.setLightCorrect(true);
        CompoundTag tag = written(chunk);
        var blending = new CompoundTag();
        blending.putInt("min_section", 0);
        blending.putInt("max_section", 16);
        tag.put("blending_data", blending);
        return written(whole(tag));
    }

    private static void section(LevelChunk chunk, BlockPos p, BlockState state) {
        chunk.getSection(chunk.getSectionIndex(p.getY())).setBlockState(p.getX() & 15, p.getY() & 15, p.getZ() & 15, state, false);
    }

    /** As the game writes it: to bytes and back, so that nothing is shared with the chunk. */
    private CompoundTag written(ChunkAccess chunk) {
        return ChunkSerializer.write(level, chunk).copy();
    }

    /** Read, and as it is when it enters the world. */
    private LevelChunk whole(CompoundTag tag) {
        LevelChunk chunk = chunks.isReadFrom(tag.copy());
        chunk.runPostLoad();
        return chunk;
    }

    private void tick(Runnable what) {
        LegacyTickTurns.run(LateWritesOnDiskTest.class, what);
    }

    private static Map<BlockPos, BlockState> blocks(LevelChunk chunk) {
        var out = new HashMap<BlockPos, BlockState>();
        for (BlockPos p : BlockPos.betweenClosed(X, chunk.getMinBuildHeight(), Z, X + 15, chunk.getMaxBuildHeight() - 1, Z + 15)) out.put(p.immutable(), chunk.getBlockState(p));
        return out;
    }

    /** All but the blocks of the sections and whether the light is right. */
    private static CompoundTag rest(CompoundTag tag) {
        CompoundTag out = tag.copy();
        out.remove("isLightOn");
        for (Tag section : out.getList("sections", Tag.TAG_COMPOUND)) ((CompoundTag) section).remove("block_states");
        return out;
    }

    /** The land above holds something under every key this is about, else the comparisons below would say nothing. */
    @Test
    void theLandOnTheDiskHasAllOfIt() {
        for (String key : Set.of("UpgradeData", "blending_data", "Heightmaps", "structures", "isLightOn")) assertTrue(disk.contains(key), key);
        for (String key : Set.of("block_ticks", "fluid_ticks", "block_entities")) assertEquals(1, disk.getList(key, Tag.TAG_COMPOUND).size(), key);
        assertEquals(1, disk.getCompound("structures").getCompound("References").size());
        assertTrue(disk.getList("PostProcessing", Tag.TAG_LIST).stream().anyMatch(t -> !((net.minecraft.nbt.ListTag) t).isEmpty()));
        assertEquals(1234L, disk.getLong("InhabitedTime"));
        assertEquals(disk, written(whole(disk)), "the game's own reading and writing changes nothing");
    }

    @Test
    void onlyTheModsBlocksAreNew() {
        var before = blocks(whole(disk));
        chunks.isReadFrom(disk.copy());
        tick(() -> assertTrue(world.setBlock(ORE.getX(), ORE.getY(), ORE.getZ(), legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_ore, 0, 2)));
        ChunkAccess chunk = LateWrites.toSave(chunks.seen());
        assertTrue(chunk instanceof LevelChunk && chunk.isUnsaved());
        CompoundTag saved = written(chunk);
        assertEquals(rest(disk), rest(saved));
        assertFalse(saved.getBoolean("isLightOn"), "it is lit when it is read again");
        before.put(ORE, Blocks.COAL_ORE.defaultBlockState());
        assertEquals(before, blocks(whole(saved)));
    }

    /** With a chest of the mod's own: it and the one of the disk are there, filled as they were. */
    @Test
    void theModsChestIsReadAgain() {
        chunks.isReadFrom(disk.copy());
        tick(() -> {
            assertTrue(world.setBlock(CHEST.getX(), CHEST.getY(), CHEST.getZ(), legacyconnector.v1_7_10.net.minecraft.init.Blocks.chest, 0, 2));
            ((legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest) world.getTileEntity(CHEST.getX(), CHEST.getY(), CHEST.getZ()))
                    .setInventorySlotContents(0, new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone, 5));
        });
        CompoundTag saved = written(LateWrites.toSave(chunks.seen()));
        LevelChunk again = whole(saved);
        assertEquals(Set.of(CHEST, OLD_CHEST), again.getBlockEntities().keySet());
        var mine = (ChestBlockEntity) again.getBlockEntities().get(CHEST);
        assertTrue(mine.getItem(0).is(Items.STONE) && mine.getItem(0).getCount() == 5);
        var old = (ChestBlockEntity) again.getBlockEntities().get(OLD_CHEST);
        assertTrue(old.getItem(4).is(Items.DIAMOND) && old.getItem(4).getCount() == 3);
        CompoundTag others = rest(saved), were = rest(disk);
        others.remove("block_entities");
        were.remove("block_entities");
        others.remove("PostProcessing"); // the chest joins its neighbour when it is in the world, as a generated one does
        were.remove("PostProcessing");
        assertEquals(were, others);
    }

    @Test
    void savedTwiceItIsTheSame() {
        chunks.isReadFrom(disk.copy());
        tick(() -> assertTrue(world.setBlock(ORE.getX(), ORE.getY(), ORE.getZ(), legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_ore, 0, 2)));
        ChunkAccess chunk = LateWrites.toSave(chunks.seen());
        CompoundTag saved = written(chunk);
        chunk.setUnsaved(false);
        assertSame(chunks.seen(), LateWrites.toSave(chunks.seen()), "it is not saved a second time");
        assertEquals(saved, written(chunk));
        assertEquals(saved, written(whole(saved)), "read and saved by the game");
    }

    /** C2ME hands over the finished chunk itself, and asks first. */
    @Test
    void theFinishedChunkItselfIsTakenToo() {
        LevelChunk chunk = chunks.isReadFrom(disk.copy());
        assertFalse(LateWrites.unsaved(chunk));
        tick(() -> assertTrue(world.setBlock(ORE.getX(), ORE.getY(), ORE.getZ(), legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_ore, 0, 2)));
        assertTrue(LateWrites.unsaved(chunk));
        assertSame(chunk, LateWrites.toSave(chunk));
        assertTrue(chunk.isUnsaved());
        assertNotNull(chunk.getBlockEntities().get(OLD_CHEST));
        assertFalse(LateWrites.unsaved(chunk), "once");
        assertEquals(rest(disk), rest(written(chunk)));
    }

    /** What nobody wrote to, or what is in the world, is the game's. */
    @Test
    void anyOtherChunkIsLeftToTheGame() {
        LevelChunk chunk = chunks.isReadFrom(disk.copy());
        tick(() -> world.getBlock(ORE.getX(), ORE.getY(), ORE.getZ()));
        assertFalse(LateWrites.unsaved(chunk));
        assertSame(chunks.seen(), LateWrites.toSave(chunks.seen()));
        tick(() -> assertTrue(world.setBlock(ORE.getX(), ORE.getY(), ORE.getZ(), legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_ore, 0, 2)));
        chunks.isNeeded();
        assertFalse(LateWrites.unsaved(chunk));
        assertSame(chunk, LateWrites.toSave(chunk));
    }

    /** The block entities of the disk cannot be read: nothing of it is written, whoever asks. */
    @Test
    void withoutTheDisksBlockEntitiesNothingIsWritten() throws Exception {
        LevelChunk chunk = chunks.isReadFrom(disk.copy());
        org.kylebeep.legacyconnector.Allocated.set(chunk, LevelChunk.class, "postLoad", (LevelChunk.PostLoadProcessor) c -> { throw new IllegalStateException("of the test"); });
        tick(() -> assertTrue(world.setBlock(ORE.getX(), ORE.getY(), ORE.getZ(), legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_ore, 0, 2)));
        assertSame(chunk, LateWrites.toSave(chunk));
        assertFalse(chunk.isUnsaved());
    }
}
