package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import legacyconnector.v1_7_10.cpw.mods.fml.common.IWorldGenerator;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;
import org.kylebeep.legacyconnector.core.LegacyModLocks;
import org.kylebeep.legacyconnector.core.worldgen.GenerationTurns;

/** Four of a generator's five runs per chunk are deep passes: they wait for their mod's turn in the same line as the normal one, nearest a player first. */
class DeepLayerTurnsTest {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    private static final class Noting implements IWorldGenerator {
        final List<Integer> chunks = new CopyOnWriteArrayList<>();

        @Override
        public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator, IChunkProvider provider) {
            chunks.add(chunkX);
        }
    }

    private static GenRegionForTests region() throws ReflectiveOperationException {
        var region = GenRegionForTests.modernHeights();
        var player = Allocated.of(ServerPlayer.class);
        Allocated.set(player, net.minecraft.world.entity.Entity.class, "chunkPosition", new ChunkPos(0, 0));
        Allocated.set(region.getLevel(), ServerLevel.class, "players", List.of(player));
        return region;
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void theDeepPassNearestAPlayerGoesFirst() throws Exception {
        var generator = new Noting();
        var lock = LegacyModLocks.of(generator);
        var g = DeepLayer1710.register(generator, 0, lock);
        org.kylebeep.legacyconnector.core.worldgen.OreWriters.learn(Noting.class.getName()); // an ore generator: its deep passes are made in their place
        List<Thread> waiting = new ArrayList<>();
        try (var held = GenerationTurns.turn(lock, 0)) {
            lock.lock();
            try {
                for (int chunk : new int[] {40, 9, 23, 2}) {
                    var region = region();
                    Thread t = new Thread(() -> DeepLayer1710.place(region, g.id(), chunk, 0, -64));
                    t.setDaemon(true);
                    t.start();
                    waiting.add(t);
                    for (int i = 0; i < 400 && t.getState() != Thread.State.TIMED_WAITING; i++) Thread.sleep(1);
                }
            } finally {
                lock.unlock();
            }
        }
        for (Thread t : waiting) t.join(20_000);
        assertEquals(List.of(2, 9, 23, 40), generator.chunks);
    }

    /** A vein in mixed rock changes from block to block; its tags are asked once for each kind. */
    @Test
    void theTagsOfABlockAreAskedOncePerRun() {
        var asked = new ArrayList<net.minecraft.world.level.block.state.BlockState>();
        var reads = new GenerationReads(null, null, new GenerationReads.Source() {
            @Override
            public net.minecraft.world.level.chunk.ChunkAccess chunk(int cx, int cz) {
                return null;
            }

            @Override
            public boolean waiting(int cx, int cz) {
                return false;
            }

            @Override
            public boolean deepslateHost(net.minecraft.world.level.block.state.BlockState state) {
                asked.add(state);
                return state.is(net.minecraft.world.level.block.Blocks.TUFF);
            }
        }, () -> 0, 0, 0, -64, 320, true, -64);
        var tuff = net.minecraft.world.level.block.Blocks.TUFF.defaultBlockState();
        var ore = net.minecraft.world.level.block.Blocks.IRON_ORE.defaultBlockState();
        for (int i = 0; i < 100; i++) {
            assertTrue(reads.deepslateHost(tuff));
            org.junit.jupiter.api.Assertions.assertFalse(reads.deepslateHost(ore));
        }
        // two blocks may share a slot, then each is asked for again
        boolean apart = (System.identityHashCode(tuff) & 63) != (System.identityHashCode(ore) & 63);
        assertEquals(apart ? 2 : 200, asked.size());
    }

    /** What a run remembers is what the ordinary path says. */
    @Test
    void aRunSaysTheSameAsTheWorld() throws Exception {
        var region = region();
        World world = World.mcc$wrap(region);
        int height = world.getActualHeight();
        List<Boolean> before = there(world);
        assertTrue(before.contains(true));
        var checked = new boolean[1];
        world.mcc$reading(() -> {
            for (int i = 0; i < 2; i++) {
                assertEquals(before, there(world));
                assertEquals(height, world.getActualHeight());
            }
            checked[0] = true;
        });
        assertTrue(checked[0]);
        assertEquals(before, there(world));
    }

    private static List<Boolean> there(World world) {
        List<Boolean> out = new ArrayList<>();
        for (int x = -40; x <= 40; x += 8) for (int z = -40; z <= 40; z += 8) out.add(world.blockExists(x, 64, z));
        return out;
    }
}
