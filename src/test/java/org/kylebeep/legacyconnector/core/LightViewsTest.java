package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LightChunk;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** On a light thread nothing reads the level: its block reads wait for the server thread, which waits for the light. */
class LightViewsTest {
    private static final BlockPos AT = new BlockPos(3, 60, 5);
    private static sun.misc.Unsafe unsafe;

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (sun.misc.Unsafe) f.get(null);
    }

    /** Made without a constructor; a block read of it is what hung the server. */
    private static final class WaitingLevel extends ServerLevel {
        MinecraftServer server;
        LitChunks chunks;

        private WaitingLevel() {
            super(null, null, null, null, null, null, null, false, 0, null, false, null);
        }

        @Override public MinecraftServer getServer() { return server; }
        @Override public ServerChunkCache getChunkSource() { return chunks; }
        @Override public BlockState getBlockState(BlockPos pos) { throw new AssertionError("reads the level at " + pos); }
    }

    private static final class LitChunks extends ServerChunkCache {
        LightChunk chunk;

        private LitChunks() {
            super(null, null, null, null, null, null, 0, 0, false, null, null, null);
        }

        @Override public LightChunk getChunkForLighting(int x, int z) { return chunk; }
    }

    private static WaitingLevel level(LightChunk chunk) throws Exception {
        var level = (WaitingLevel) unsafe.allocateInstance(WaitingLevel.class);
        level.server = (MinecraftServer) unsafe.allocateInstance(DedicatedServer.class); // its thread is not this one
        level.chunks = (LitChunks) unsafe.allocateInstance(LitChunks.class);
        level.chunks.chunk = chunk;
        return level;
    }

    @Test
    void aLightThreadReadsTheChunkBeingLit() throws Exception {
        var stone = Blocks.STONE.defaultBlockState();
        var chunk = (LightChunk) Proxy.newProxyInstance(LightChunk.class.getClassLoader(), new Class<?>[] {LightChunk.class}, (p, m, a) -> switch (m.getName()) {
            case "getBlockState" -> stone;
            case "hashCode" -> 1;
            default -> null;
        });
        var view = LightViews.forGame(stone, level(chunk), AT);
        assertEquals(stone, view.getBlockState(AT));
        assertEquals(stone, view.getBlockState(AT.east(20)));
    }

    @Test
    void aLightThreadReadsNothingWhereNoChunkIsLit() throws Exception {
        assertSame(EmptyBlockGetter.INSTANCE, LightViews.forGame(Blocks.STONE.defaultBlockState(), level(null), AT));
    }

    @Test
    void aViewThatIsNoLevelStaysAsItIs() {
        assertSame(EmptyBlockGetter.INSTANCE, LightViews.forGame(Blocks.STONE.defaultBlockState(), EmptyBlockGetter.INSTANCE, AT));
    }
}
