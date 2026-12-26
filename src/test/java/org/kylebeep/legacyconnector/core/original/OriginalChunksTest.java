package org.kylebeep.legacyconnector.core.original;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** An old chunk goes through the game's own upgrade and comes out with its mods' blocks where they were. */
class OriginalChunksTest {
    @TempDir
    Path world;

    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @AfterAll
    static void forget() {
        OriginalIds.onLevelRead(new CompoundTag(), Path.of("level.dat"));
    }

    /** Stand-ins for hosted blocks: the metadata shows in the state. */
    private static final OriginalLane LANE = (name, meta) -> switch (name) {
        case "somemod:low", "somemod:high" -> (name.endsWith("low") ? Blocks.WHEAT : Blocks.WATER).defaultBlockState()
                .setValue(name.endsWith("low") ? net.minecraft.world.level.block.CropBlock.AGE : net.minecraft.world.level.block.LiquidBlock.LEVEL, meta);
        default -> null;
    };

    private static final UnaryOperator<CompoundTag> GAME = tag -> DataFixTypes.CHUNK.updateToCurrentVersion(DataFixers.getDataFixer(), tag,
            tag.contains("DataVersion") ? tag.getInt("DataVersion") : 99);

    private void table() {
        ListTag ids = new ListTag();
        for (var e : List.of("\u0001minecraft:stone=1", "\u0001somemod:low=200", "\u0001somemod:high=700", "\u0001gone:block=701")) {
            CompoundTag one = new CompoundTag();
            one.putString("K", e.substring(0, e.indexOf('=')));
            one.putInt("V", Integer.parseInt(e.substring(e.indexOf('=') + 1)));
            ids.add(one);
        }
        CompoundTag fml = new CompoundTag();
        fml.put("ItemData", ids);
        CompoundTag root = new CompoundTag();
        root.put("Data", new CompoundTag());
        root.put("FML", fml);
        OriginalIds.onLevelRead(root, world.resolve("level.dat"));
        OriginalChunks.lanes = () -> List.of(LANE);
    }

    private static void put(byte[] blocks, byte[] add, byte[] data, int x, int y, int z, int number, int meta) {
        int i = y << 8 | z << 4 | x, shift = (i & 1) * 4;
        blocks[i] = (byte) number;
        add[i >> 1] |= (byte) ((number >> 8) << shift);
        data[i >> 1] |= (byte) (meta << shift);
    }

    /** A chunk as 1.7.10 saved it: stone floor, mod blocks below and above 255 in section 0, one more in section 3 where nothing else is. */
    private static CompoundTag chunk() {
        ListTag sections = new ListTag();
        for (int y : new int[] {0, 3}) {
            byte[] blocks = new byte[4096], add = new byte[2048], data = new byte[2048];
            if (y == 0) {
                for (int i = 0; i < 256; i++) blocks[i] = 1;
                put(blocks, add, data, 1, 1, 2, 200, 3);
                put(blocks, add, data, 2, 1, 2, 700, 5);
                put(blocks, add, data, 3, 1, 2, 701, 7);
            } else {
                put(blocks, add, data, 4, 5, 6, 700, 1);
            }
            CompoundTag s = new CompoundTag();
            s.putByte("Y", (byte) y);
            s.putByteArray("Blocks", blocks);
            s.putByteArray("Add", add);
            s.putByteArray("Data", data);
            s.putByteArray("BlockLight", new byte[2048]);
            s.putByteArray("SkyLight", new byte[2048]);
            sections.add(s);
        }
        CompoundTag level = new CompoundTag();
        level.putInt("xPos", 2);
        level.putInt("zPos", -1);
        level.putByte("TerrainPopulated", (byte) 1);
        level.putByte("LightPopulated", (byte) 1);
        level.put("Sections", sections);
        level.put("Entities", new ListTag());
        level.put("TileEntities", new ListTag());
        CompoundTag root = new CompoundTag();
        root.put("Level", level);
        return root;
    }

    private static BlockState at(CompoundTag upgraded, int x, int y, int z) {
        ListTag sections = upgraded.getList("sections", Tag.TAG_COMPOUND);
        for (int i = 0; i < sections.size(); i++) {
            CompoundTag s = sections.getCompound(i);
            if (s.getByte("Y") != y >> 4 || !s.contains("block_states")) continue;
            return PalettedContainer.codecRW(Block.BLOCK_STATE_REGISTRY, BlockState.CODEC, PalettedContainer.Strategy.SECTION_STATES, Blocks.AIR.defaultBlockState())
                    .parse(NbtOps.INSTANCE, s.getCompound("block_states")).getOrThrow().get(x, y & 15, z);
        }
        return Blocks.AIR.defaultBlockState();
    }

    @Test
    void theModsBlocksStayWithTheirMetadata() throws Exception {
        table();
        CompoundTag saved = chunk(), before = saved.copy();
        Path kept = world.resolve("kept");
        CompoundTag out = OriginalChunks.upgrade(saved, GAME, kept);
        assertEquals(before, saved, "the chunk as read is not changed");
        assertEquals(Blocks.STONE.defaultBlockState(), at(out, 1, 0, 2));
        assertEquals(LANE.block("somemod:low", 3), at(out, 1, 1, 2));
        assertEquals(LANE.block("somemod:high", 5), at(out, 2, 1, 2));
        assertEquals(LANE.block("somemod:high", 1), at(out, 4, 53, 6));
        assertEquals(Blocks.AIR.defaultBlockState(), at(out, 3, 1, 2), "no mod here has it");

        CompoundTag noted = NbtIo.readCompressed(kept.resolve("c.2.-1.nbt"), NbtAccounter.unlimitedHeap()).getList("blocks", Tag.TAG_COMPOUND).getCompound(0);
        assertEquals("gone:block", noted.getString("name"));
        assertEquals(7, noted.getByte("meta"));
        assertEquals(35, noted.getInt("x"));
        assertEquals(-14, noted.getInt("z"));
    }

    @Test
    void theGameAloneLosesThem() {
        CompoundTag out = GAME.apply(chunk());
        assertTrue(at(out, 2, 1, 2).isAir());
        assertTrue(!at(out, 1, 1, 2).equals(LANE.block("somemod:low", 3)), "number 200 is another block to the game");
    }

    @Test
    void otherChunksAndWorldsPassThrough() {
        table();
        CompoundTag modern = new CompoundTag();
        modern.putInt("DataVersion", 3955);
        assertEquals(modern, OriginalChunks.upgrade(modern, tag -> tag, null));
        CompoundTag old = chunk();
        OriginalIds.onLevelRead(new CompoundTag(), world.resolve("level.dat"));
        assertTrue(OriginalChunks.upgrade(old, tag -> tag, null) == old);
    }

    /** One chunk that breaks the conversion is left to the game. */
    @Test
    void aBrokenChunkIsLeftToTheGame() {
        table();
        CompoundTag broken = chunk();
        CompoundTag[] given = new CompoundTag[2];
        int[] calls = {0};
        CompoundTag out = OriginalChunks.upgrade(broken, tag -> {
            given[calls[0]++] = tag;
            if (calls[0] == 1) {
                CompoundTag bad = new CompoundTag();
                CompoundTag section = new CompoundTag();
                section.putByte("Y", (byte) 0);
                CompoundTag states = new CompoundTag();
                states.putString("palette", "not a palette");
                section.put("block_states", states);
                ListTag list = new ListTag();
                list.add(section);
                bad.put("sections", list);
                return bad;
            }
            return tag;
        }, null);
        assertEquals(2, calls[0]);
        assertEquals(broken, out);
        assertTrue(Files.notExists(world.resolve("kept")));
    }
}
