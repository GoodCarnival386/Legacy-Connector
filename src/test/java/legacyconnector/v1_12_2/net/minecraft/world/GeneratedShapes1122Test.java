package legacyconnector.v1_12_2.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** What the finished chunk may still shape: what connects to its neighbours, not what falls when nothing holds it (1.12.2 left that alone). */
class GeneratedShapes1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void whatHangsOrStandsOnSomethingIsLeftAlone() {
        for (var b : List.of(Blocks.VINE, Blocks.POPPY, Blocks.SHORT_GRASS, Blocks.OAK_SAPLING, Blocks.LILY_PAD, Blocks.TORCH, Blocks.WALL_TORCH, Blocks.REDSTONE_TORCH,
                Blocks.LADDER, Blocks.LEVER, Blocks.STONE_BUTTON, Blocks.COCOA, Blocks.SNOW, Blocks.WHITE_CARPET, Blocks.OAK_SIGN, Blocks.OAK_WALL_SIGN,
                Blocks.STONE_PRESSURE_PLATE, Blocks.REPEATER, Blocks.ROSE_BUSH, Blocks.WHITE_WALL_BANNER, Blocks.TRIPWIRE_HOOK, Blocks.OAK_DOOR,
                Blocks.RED_BED, Blocks.RAIL, Blocks.CACTUS, Blocks.SUGAR_CANE, Blocks.NETHER_PORTAL, Blocks.OAK_LEAVES, Blocks.CHEST, Blocks.STONE)) {
            assertFalse(World.mcc$shapedByNeighbours(b.defaultBlockState()), b.toString());
        }
    }

    @Test
    void whatConnectsIsStillShaped() {
        for (var b : List.of(Blocks.OAK_FENCE, Blocks.GLASS_PANE, Blocks.IRON_BARS, Blocks.COBBLESTONE_WALL, Blocks.OAK_STAIRS, Blocks.REDSTONE_WIRE, Blocks.CHORUS_PLANT,
                Blocks.OAK_FENCE_GATE, Blocks.TRIPWIRE, Blocks.GRASS_BLOCK, Blocks.NOTE_BLOCK, Blocks.SAND, Blocks.GRAVEL,
                Blocks.RED_SAND, Blocks.WHITE_CONCRETE_POWDER, Blocks.ANVIL, Blocks.FIRE, Blocks.WATER, Blocks.LAVA)) {
            assertTrue(World.mcc$shapedByNeighbours(b.defaultBlockState()), b.toString());
        }
    }

    /** A chunk that notes what it is asked to shape when it is finished. */
    private static class Noted extends net.minecraft.world.level.chunk.ProtoChunk {
        Set<net.minecraft.core.BlockPos> marked;

        Noted() {
            super(null, null, null, null, null);
        }

        @Override public void markPosForPostprocessing(net.minecraft.core.BlockPos pos) { marked.add(pos.immutable()); }
        @Override public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(net.minecraft.core.BlockPos pos) { return null; }
        @Override public void removeBlockEntity(net.minecraft.core.BlockPos pos) { }
    }

    private static class Region extends net.minecraft.server.level.WorldGenRegion {
        Map<net.minecraft.core.BlockPos, BlockState> blocks;
        Noted chunk;
        net.minecraft.server.level.ServerLevel level;

        Region() {
            super(null, null, null, null);
        }

        @Override public net.minecraft.world.level.ChunkPos getCenter() { return new net.minecraft.world.level.ChunkPos(0, 0); }
        @Override public boolean hasChunk(int x, int z) { return true; }
        @Override public net.minecraft.server.level.ServerLevel getLevel() { return level; }
        @Override public int getMinBuildHeight() { return 0; }
        @Override public int getMaxBuildHeight() { return 256; }
        @Override public int getHeight() { return 256; }
        @Override public net.minecraft.world.level.chunk.ChunkAccess getChunk(int x, int z) { return chunk; }
        @Override public net.minecraft.world.level.chunk.ChunkAccess getChunk(net.minecraft.core.BlockPos pos) { return chunk; }
        @Override public net.minecraft.world.level.chunk.ChunkAccess getChunk(int x, int z, net.minecraft.world.level.chunk.status.ChunkStatus status, boolean must) { return chunk; }
        @Override public BlockState getBlockState(net.minecraft.core.BlockPos pos) { return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState()); }
        @Override public net.minecraft.world.level.material.FluidState getFluidState(net.minecraft.core.BlockPos pos) { return getBlockState(pos).getFluidState(); }
        @Override public boolean setBlock(net.minecraft.core.BlockPos pos, BlockState state, int flags, int limit) { blocks.put(pos.immutable(), state); return true; }
        @Override public boolean setBlock(net.minecraft.core.BlockPos pos, BlockState state, int flags) { return setBlock(pos, state, flags, 512); }
    }

    private static Region region() throws ReflectiveOperationException {
        var region = Allocated.of(Region.class);
        region.blocks = new HashMap<>();
        region.chunk = Allocated.of(Noted.class);
        region.chunk.marked = new HashSet<>();
        region.level = Allocated.of(net.minecraft.server.level.ServerLevel.class);
        Allocated.set(region.level, net.minecraft.world.level.Level.class, "dimension", net.minecraft.world.level.Level.END); // its sea level needs no generator
        return region;
    }

    private static World over(Region region) {
        return new World(region);
    }

    /** A vine from y 52 down to 44 crosses the section border at 48; the update began under the border and took the rest of the vine away above it. */
    @Test
    void aLongVineAcrossASectionBorderIsNotTouchedAgain() throws ReflectiveOperationException {
        var region = region();
        var world = over(region);
        for (int y = 52; y >= 44; y--) {
            assertTrue(world.setBlockState(new BlockPos(3, y, 5), legacyconnector.v1_12_2.net.minecraft.init.Blocks.VINE.getStateFromMeta(8), 2));
            assertTrue(world.mcc$setModernState(new BlockPos(4, y, 5), Blocks.VINE.defaultBlockState(), 2));
        }
        assertEquals(18, region.blocks.values().stream().filter(s -> s.is(Blocks.VINE)).count());
        assertEquals(Set.of(), region.chunk.marked);
    }

    @Test
    void aFencePaneAndStairAtAChunkBorderStillConnect() throws ReflectiveOperationException {
        var region = region();
        var world = over(region);
        var old = List.of(legacyconnector.v1_12_2.net.minecraft.init.Blocks.OAK_FENCE, legacyconnector.v1_12_2.net.minecraft.init.Blocks.GLASS_PANE,
                legacyconnector.v1_12_2.net.minecraft.init.Blocks.OAK_STAIRS);
        var now = List.of(Blocks.OAK_FENCE, Blocks.GLASS_PANE, Blocks.OAK_STAIRS);
        for (int i = 0; i < 3; i++) {
            assertTrue(world.setBlockState(new BlockPos(15, 60 + i, 5), old.get(i).getDefaultState(), 2));
            assertTrue(world.mcc$setModernState(new BlockPos(15, 70 + i, 5), now.get(i).defaultBlockState(), 2));
        }
        assertEquals(6, region.chunk.marked.size());
    }
}
