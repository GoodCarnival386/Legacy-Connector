package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import testmod1710.OwnWorld1710;

/** A world a 1.7.10 mod makes itself keeps its blocks in the provider its class answers in {@code createChunkProvider}. */
class OwnWorlds1710Test {
    @BeforeAll
    static void game() {
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theProviderOfTheClassIsAskedOnceAndIsTheWorlds() {
        var world = new OwnWorld1710.Building();
        assertEquals(1, world.asked);
        assertInstanceOf(OwnWorld1710.Chunks.class, world.getChunkProvider());
        assertFalse(world.blockExists(5, 64, 5));
        world.setBlock(5, 64, 5, Blocks.stone);
        assertTrue(world.blockExists(5, 64, 5));
        assertFalse(world.blockExists(5, 256, 5));
    }

    @Test
    void blocksStayWhereTheyArePut() {
        var world = new OwnWorld1710.Building();
        assertTrue(world.setBlock(-3, 70, 40, Blocks.wool, 4, 3));
        assertSame(Blocks.wool, world.getBlock(-3, 70, 40));
        assertEquals(4, world.getBlockMetadata(-3, 70, 40));
        assertFalse(world.setBlock(-3, 70, 40, Blocks.wool, 4, 3), "nothing changed");
        assertTrue(world.setBlockMetadataWithNotify(-3, 70, 40, 7, 3));
        assertEquals(7, world.getBlockMetadata(-3, 70, 40));
        assertFalse(world.isAirBlock(-3, 70, 40));
        assertTrue(world.isAirBlock(-3, 71, 40));
        assertFalse(world.setBlock(0, 256, 0, Blocks.stone, 0, 3));
        assertSame(Blocks.air, world.getBlock(0, -1, 0));
        assertTrue(world.setBlockToAir(-3, 70, 40));
        assertTrue(world.isAirBlock(-3, 70, 40));
    }

    @Test
    void aBlockIsToldAndHasItsTileEntity() {
        var world = new OwnWorld1710.Building();
        var machine = new OwnWorld1710.Machine();
        assertTrue(world.setBlock(17, 5, -1, machine, 2, 3));
        assertEquals(java.util.List.of("added 17 5 -1"), machine.told);
        var part = assertInstanceOf(OwnWorld1710.Part.class, world.getTileEntity(17, 5, -1));
        assertSame(part, world.getTileEntity(17, 5, -1));
        assertSame(world, part.getWorldObj());
        assertEquals(17, part.xCoord);
        assertEquals(-1, part.zCoord);
        assertEquals(java.util.List.of(part), World.mcc$get$loadedTileEntityList(world));
        world.getChunkFromChunkCoords(1, -1).onChunkLoad();
        world.setBlock(17, 5, -1, Blocks.stone, 0, 3);
        assertEquals(java.util.List.of("added 17 5 -1", "broken 2"), machine.told);
        assertTrue(part.isInvalid());
        assertNull(world.getTileEntity(17, 5, -1));
    }

    @Test
    void theBlockBesideIsTold() {
        var world = new OwnWorld1710.Building();
        var machine = new OwnWorld1710.Machine();
        world.setBlock(0, 5, 0, machine, 0, 2);
        machine.told.clear();
        world.setBlock(0, 6, 0, new OwnWorld1710.Machine(), 0, 3);
        assertEquals(java.util.List.of("beside BlockAir"), machine.told);
        world.setBlock(0, 7, 0, machine, 0, 2);
        machine.told.clear();
        world.notifyBlocksOfNeighborChange(0, 6, 0, Blocks.stone, 1);
        assertEquals(1, machine.told.size(), "not the one above");
        world.scheduleBlockUpdate(0, 5, 0, machine, 4);
        assertFalse(world.isBlockTickScheduledThisTick(0, 5, 0, machine));
    }

    @Test
    void aWorldWithoutAProviderIsEmptyAndRefuses() {
        for (World world : new World[] {new OwnWorld1710.Fake(), new OwnWorld1710.Broken()}) {
            assertSame(Blocks.air, world.getBlock(0, 64, 0));
            assertFalse(world.setBlock(0, 64, 0, Blocks.stone, 0, 3));
            assertNull(world.getTileEntity(0, 64, 0));
            assertFalse(world.blockExists(0, 64, 0));
            world.removeTileEntity(0, 64, 0);
            assertNotNull(world.getChunkFromChunkCoords(0, 0));
            assertNotNull(world.getChunkProvider());
        }
    }
}
