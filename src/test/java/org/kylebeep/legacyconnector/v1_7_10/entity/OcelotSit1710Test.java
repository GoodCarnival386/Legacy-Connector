package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIOcelotSit;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderEnd;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Cats1710;
import testmod1710.GridWorld1710;

/** EntityAIOcelotSit and WorldProviderEnd.createChunkGenerator of 1.7.10, read from their bytecode, for a mod's subclass. */
class OcelotSit1710Test {
    private GridWorld1710 land;
    private Cats1710.Cat cat;
    private EntityAIOcelotSit task;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void home() throws ReflectiveOperationException {
        land = Allocated.of(Cats1710.Seeded.class).reset();
        cat = HostedMob1710.of(Cats1710.Cat.class);
        cat.land = land;
        cat.setPosition(0.5, 64.0, 0.5);
        cat.setTamed(true);
        task = new EntityAIOcelotSit(cat, 1.33);
    }

    @Test
    void itSitsOnTheClosestPlace() {
        assertFalse(task.shouldExecute(), "nothing to sit on");
        land.setBlock(6, 64, 0, Blocks.lit_furnace, 0, 3);
        land.setBlock(3, 64, 0, Blocks.bed, 0, 3);
        land.setBlock(2, 64, 0, Blocks.bed, 8, 3); // the head
        land.setBlock(1, 64, 0, Blocks.lit_furnace, 0, 3);
        land.setBlock(1, 65, 0, Blocks.stone, 0, 3); // covered
        assertTrue(task.shouldExecute());
        task.startExecuting();
        assertEquals(List.of("3.5 65.0 0.5 1.33"), cat.walks);
        task.updateTask();
        assertFalse(cat.isSitting(), "still on its way");
        assertEquals(2, cat.walks.size());
        cat.setPosition(3.5, 65.0, 0.5);
        task.updateTask();
        assertTrue(cat.isSitting());
        assertTrue(task.continueExecuting());
        land.setBlockToAir(3, 64, 0);
        assertFalse(task.continueExecuting());
        task.resetTask();
        assertFalse(cat.isSitting());
    }

    @Test
    void itGivesUpAPlaceItCannotReach() {
        land.setBlock(3, 64, 0, Blocks.lit_furnace, 0, 3);
        assertTrue(task.shouldExecute());
        task.startExecuting();
        for (int i = 0; i < 60; i++) task.updateTask();
        assertTrue(task.continueExecuting());
        task.updateTask();
        assertFalse(task.continueExecuting());
    }

    @Test
    void anOpenChestIsNoSeatAndAStrayStaysOff() {
        land.setBlock(3, 64, 0, Blocks.chest, 0, 3);
        var chest = new TileEntityChest();
        land.setTileEntity(3, 64, 0, chest);
        assertTrue(task.shouldExecute());
        chest.numPlayersUsing = 1;
        assertFalse(task.shouldExecute());
        chest.numPlayersUsing = 0;
        cat.setTamed(false);
        assertFalse(task.shouldExecute());
    }

    @Test
    void aDimensionLikeTheEndHasItsIsland() {
        var provider = new Cats1710.EndLike();
        assertNull(provider.createChunkGenerator());
        provider.worldObj = land;
        assertInstanceOf(ChunkProviderEnd.class, provider.createChunkGenerator());
    }
}
