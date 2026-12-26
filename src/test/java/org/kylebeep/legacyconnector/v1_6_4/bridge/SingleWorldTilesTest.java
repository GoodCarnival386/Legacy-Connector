package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Predicate;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What the client's tile entity of a 1.2.5 mod takes over from the server's. */
class SingleWorldTilesTest {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    public static class Engine {
        public float heat;
        public Machine tile;
    }

    /** The shape of IndustrialCraft 2's machines: a facing and a state in private fields of the base class. */
    public static class Machine extends TileEntity {
        private short facing;
        private boolean active;
        public int[] tanks = new int[2];
        public ItemStack[] inventory = new ItemStack[2];
        public Engine engine = new Engine();
        public String owner;
    }

    private static final Predicate<Class<?>> MOD = c -> c == Machine.class || c == Engine.class;

    @Test
    void theClientsTileFollowsTheServers() {
        Machine server = new Machine(), client = new Machine();
        server.xCoord = 5;
        server.facing = 3;
        server.active = true;
        server.tanks[1] = 1000;
        server.owner = "someone";
        server.inventory[0] = ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(Items.COAL, 4));
        server.engine.heat = 20;
        server.engine.tile = server;
        client.engine.tile = client;
        Engine own = client.engine;
        SingleWorldTiles.copy(server, client, MOD);
        assertEquals(3, client.facing);
        assertTrue(client.active);
        assertEquals(1000, client.tanks[1]);
        assertNotSame(server.tanks, client.tanks);
        assertEquals("someone", client.owner);
        assertEquals(4, client.inventory[0].mcc$count());
        assertNotSame(server.inventory[0], client.inventory[0]);
        assertEquals(20, client.engine.heat);
        assertEquals(own, client.engine, "an object of the mod stays the client's own");
        assertEquals(client, client.engine.tile, "and keeps its tile entity");
        assertEquals(0, client.xCoord, "the game's own fields are not the mod's");
        server.inventory[0] = null;
        SingleWorldTiles.copy(server, client, MOD);
        assertNull(client.inventory[0]);
    }
}
