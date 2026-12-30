package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import legacyconnector.v1_7_10.net.minecraft.client.multiplayer.WorldClient;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.NumberTablesReset;

/** The one world of a 1.0 to 1.2.5 mod in single player: what it does with the client's copy happens in the server's world. */
@ExtendWith(NumberTablesReset.class)
class OneWorld125Test {
    private static final legacyconnector.v1_7_10.net.minecraft.block.Block GLOWSTONE = legacyconnector.v1_7_10.net.minecraft.init.Blocks.glowstone;
    private static final BlockPos AT = new BlockPos(1, 64, 1);
    private BlocksLevel client, server;
    private MinecraftServer game;
    private World world;

    @BeforeEach
    void worlds() throws Exception {
        GameForTests.boot();
        GameForTests.living();
        Mc125Host.registerSingleWorld(OneWorld125Test.class);
        client = BlocksLevel.of(Map.of()).withServer();
        client.writes = true;
        Allocated.set(client, Level.class, "isClientSide", true);
        server = BlocksLevel.of(Map.of()).withServer();
        server.writes = true;
        game = Allocated.of(IntegratedServer.class);
        Allocated.set(game, MinecraftServer.class, "levels", new java.util.LinkedHashMap<>(Map.of(Level.OVERWORLD, server)));
        Allocated.set(game, net.minecraft.util.thread.BlockableEventLoop.class, "pendingRunnables", new java.util.concurrent.ConcurrentLinkedQueue<Runnable>());
        Allocated.set(server, net.minecraft.server.level.ServerLevel.class, "server", game);
        var own = BlocksLevel.class.getDeclaredField("server");
        own.setAccessible(true);
        own.set(server, game);
        current(game);
        world = new WorldClient(client);
    }

    @AfterEach
    void gone() throws Exception {
        current(null);
        BlockWriteHooks.clear();
        var mods = Mc125Host.class.getDeclaredField("SINGLE_WORLD");
        mods.setAccessible(true);
        ((java.util.Set<?>) mods.get(null)).clear();
    }

    private static void current(MinecraftServer server) throws Exception {
        var field = ServerLifecycleHooks.class.getDeclaredField("currentServer");
        field.setAccessible(true);
        field.set(null, server);
    }

    private void serverThreadIs(Thread thread) throws Exception {
        Allocated.set(game, MinecraftServer.class, "serverThread", thread);
    }

    /** Runs what the server was given, on its thread. */
    private int serverTasks() throws Exception {
        var field = net.minecraft.util.thread.BlockableEventLoop.class.getDeclaredField("pendingRunnables");
        field.setAccessible(true);
        var tasks = new ArrayList<Runnable>();
        for (Queue<?> q = (Queue<?>) field.get(game); !q.isEmpty();) tasks.add((Runnable) q.poll());
        serverThreadIs(Thread.currentThread());
        tasks.forEach(Runnable::run);
        serverThreadIs(new Thread());
        return tasks.size();
    }

    @Test
    void onTheServersThreadTheClientsWorldIsTheServers() throws Exception {
        serverThreadIs(Thread.currentThread());
        server.put(AT, Blocks.GLOWSTONE.defaultBlockState());
        assertSame(GLOWSTONE, world.getBlock(1, 64, 1));
        world.setBlock(2, 64, 1, GLOWSTONE, 0, 2);
        assertTrue(server.getBlockState(AT.east()).is(Blocks.GLOWSTONE));
        assertTrue(client.getBlockState(AT.east()).isAir(), "the client hears of it from the server");
        serverThreadIs(new Thread());
        assertSame(legacyconnector.v1_7_10.net.minecraft.init.Blocks.air, world.getBlock(1, 64, 1), "on the client's own thread it stays the client's");
    }

    @Test
    void aBlockATickHookChangesIsChangedOnTheServer() throws Exception {
        serverThreadIs(new Thread());
        world.setBlock(1, 64, 1, GLOWSTONE, 0, 2);
        assertEquals(0, serverTasks(), "outside a hook the client's world is only drawn from");
        OneWorld125.enter();
        try {
            world.setBlock(2, 64, 1, legacyconnector.v1_7_10.net.minecraft.init.Blocks.wool, 3, 2);
            world.setBlockMetadataWithNotify(2, 64, 1, 5, 2);
        } finally {
            OneWorld125.exit();
        }
        assertTrue(server.getBlockState(AT.east()).isAir(), "not from the client's thread");
        assertEquals(2, serverTasks());
        assertTrue(server.getBlockState(AT.east()).is(Blocks.LIME_WOOL), "" + server.getBlockState(AT.east()));
        assertTrue(client.getBlockState(AT.east()).is(Blocks.LIME_WOOL));
        assertTrue(server.getBlockState(AT).isAir());
    }

    /** An item with the view slot, which a mixin gives every entity in the game. */
    private static final class Slotted extends net.minecraft.world.entity.item.ItemEntity implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view;

        Slotted(Level level) {
            super(net.minecraft.world.entity.EntityType.ITEM, level);
        }

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }
    }

    /** Tale of Kingdoms makes its people in its tick, Portal Gun its ball. */
    @Test
    void whatATickHookSpawnsIsSpawnedOnTheServer() throws Exception {
        serverThreadIs(new Thread());
        legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem outside = new legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem(world, 1, 64, 1);
        assertSame(client, outside.mcc$entity.level());
        OneWorld125.enter();
        legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem item;
        try {
            item = new legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem(world, 1, 64, 1);
            assertSame(server, item.mcc$entity.level());
            item.mcc$entity = new Slotted(server);
            assertTrue(world.spawnEntityInWorld(item));
        } finally {
            OneWorld125.exit();
        }
        assertTrue(server.entities.isEmpty(), "not from the client's thread");
        assertEquals(1, serverTasks());
        assertEquals(List.of(item.mcc$entity), server.entities);
        assertTrue(client.entities.isEmpty());
    }

    /** NotEnoughItems removes the drops of the client's world, ThaumCraft's mask hurts mobs there. */
    @Test
    void whatATickHookDoesToAnEntityReachesTheServers() throws Exception {
        serverThreadIs(new Thread());
        var there = new Slotted(server);
        var here = new Slotted(client);
        here.setId(there.getId());
        server.entities.add(there);
        var item = org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(here);
        OneWorld125.enter();
        try {
            item.setFire(5);
            item.setDead();
        } finally {
            OneWorld125.exit();
        }
        assertFalse(there.isRemoved());
        assertEquals(2, serverTasks());
        assertTrue(there.isRemoved());
        assertEquals(100, there.getRemainingFireTicks());
        assertTrue(here.isRemoved());
    }

    @Test
    void anotherVersionsModsKeepTwoWorlds() throws Exception {
        var mods = Mc125Host.class.getDeclaredField("SINGLE_WORLD");
        mods.setAccessible(true);
        ((java.util.Set<?>) mods.get(null)).clear();
        serverThreadIs(Thread.currentThread());
        server.put(AT, Blocks.GLOWSTONE.defaultBlockState());
        assertSame(legacyconnector.v1_7_10.net.minecraft.init.Blocks.air, world.getBlock(1, 64, 1));
    }

    /** The shape of Aether 1.0's, with gold for its water (which asks for the game's fluids): on glowstone it becomes the portal, and the mod builds all of it. */
    private static final class Portal implements BlockWriteHooks.Hook {
        final List<String> calls = new ArrayList<>();
        boolean builds;

        @Override
        public Object find(World world, int x, int y, int z, int id) {
            calls.add("find " + id);
            return id == 41 ? this : null;
        }

        @Override
        public int replace(Object found, World world, int x, int y, int z, int id) {
            if (world.getBlock(x, y - 1, z) != GLOWSTONE) return id;
            if (builds) for (int up = 0; up < 3; up++) world.setBlock(x, y + up, z, legacyconnector.v1_7_10.net.minecraft.init.Blocks.portal, 2, 2);
            return 90;
        }

        @Override
        public void after(Object found, World world, int x, int y, int z, int id) {
            calls.add("after " + id);
        }
    }

    /** As the mixin does: the write goes on as it is when the hooks have no answer. */
    private boolean write(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        Boolean result = BlockWriteHooks.asked(server, pos, state, 11, 512);
        return result != null ? result : server.setBlock(pos, state, 11, 512);
    }

    @Test
    void theHookOfAnEditedWorldChoosesTheBlock() throws Exception {
        serverThreadIs(Thread.currentThread());
        Portal portal = new Portal();
        BlockWriteHooks.register(portal);
        BlockWriteHooks.register(portal);
        var gold = Blocks.GOLD_BLOCK.defaultBlockState();
        assertTrue(write(AT, gold));
        assertEquals(gold, server.getBlockState(AT), "no frame: it stays what it is");
        assertEquals(List.of("find 41", "after 41"), portal.calls);
        server.put(AT.below(), Blocks.GLOWSTONE.defaultBlockState());
        server.put(AT, Blocks.AIR.defaultBlockState());
        assertTrue(write(AT, gold));
        assertTrue(server.getBlockState(AT).is(Blocks.NETHER_PORTAL), "" + server.getBlockState(AT));
        server.put(AT, Blocks.AIR.defaultBlockState());
        portal.builds = true;
        assertTrue(write(AT, gold), "the bucket was used, though the portal stood before the last write");
        assertEquals(net.minecraft.core.Direction.Axis.Z, server.getBlockState(AT).getValue(net.minecraft.world.level.block.NetherPortalBlock.AXIS), "as the mod built it");
        assertTrue(server.getBlockState(AT.above(2)).is(Blocks.NETHER_PORTAL));
        assertNull(BlockWriteHooks.asked(server, AT, Blocks.CHERRY_PLANKS.defaultBlockState(), 3, 512), "no old game had a number for it");
    }

    @Test
    void aFailingHookLeavesTheWriteAlone() throws Exception {
        serverThreadIs(Thread.currentThread());
        BlockWriteHooks.register(new BlockWriteHooks.Hook() {
            @Override
            public Object find(World world, int x, int y, int z, int id) {
                throw new NullPointerException("no player yet");
            }

            @Override
            public int replace(Object found, World world, int x, int y, int z, int id) {
                return 0;
            }

            @Override
            public void after(Object found, World world, int x, int y, int z, int id) {}
        });
        assertTrue(write(AT, Blocks.STONE.defaultBlockState()));
        assertTrue(server.getBlockState(AT).is(Blocks.STONE));
    }

    @Test
    void onlyTheWorldTheirPlayerIsInIsAskedFor() throws Exception {
        serverThreadIs(Thread.currentThread());
        assertFalse(OneWorld125.known(client));
        var other = BlocksLevel.of(Map.of()).withServer();
        assertFalse(OneWorld125.known(other), "another server's level");
    }
}
