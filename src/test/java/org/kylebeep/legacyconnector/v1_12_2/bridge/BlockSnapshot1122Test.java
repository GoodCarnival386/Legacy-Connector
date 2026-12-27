package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.common.util.BlockSnapshot;
import legacyconnector.v1_12_2.net.minecraftforge.event.ForgeEventFactory;
import legacyconnector.v1_12_2.net.minecraftforge.event.world.BlockEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge 1.12.2's snapshot of a block: what restore() asks first, how it is saved, and the event of several blocks placed by no player. */
class BlockSnapshot1122Test {
    private static final BlockPos AT = new BlockPos(3, 70, -5);
    private static final legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos OLD = legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of(AT);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static BlocksLevel stone() throws ReflectiveOperationException {
        return BlocksLevel.of(Map.of(AT, Blocks.STONE.defaultBlockState())).withServer().writable();
    }

    @Test
    void anotherBlockIsOnlyReplacedByForce() throws ReflectiveOperationException {
        var level = stone();
        var snapshot = BlockSnapshot.getBlockSnapshot(WorldBridge1122.wrap(level), OLD);
        assertTrue(snapshot.restore(), "nothing changed");
        level.put(AT, Blocks.GOLD_BLOCK.defaultBlockState());
        assertFalse(snapshot.restore());
        assertTrue(level.getBlockState(AT).is(Blocks.GOLD_BLOCK));
        assertTrue(snapshot.restore(true, false));
        assertTrue(level.getBlockState(AT).is(Blocks.STONE));
    }

    @Test
    void itIsSavedAndReadAgain() throws ReflectiveOperationException {
        var snapshot = BlockSnapshot.getBlockSnapshot(WorldBridge1122.wrap(stone()), OLD);
        var tag = new NBTTagCompound();
        snapshot.writeToNBT(tag);
        var read = BlockSnapshot.readFromNBT(tag);
        assertEquals("minecraft:stone", read.getRegistryName().toString());
        assertSame(snapshot.getReplacedBlock().getBlock(), read.getReplacedBlock().getBlock());
        assertEquals(snapshot, read);
        assertEquals(snapshot.hashCode(), read.hashCode());
        assertNull(read.getTileEntity(), "it had none");
    }

    public static class Listener {
        BlockEvent.EntityPlaceEvent heard;

        @SubscribeEvent
        public void placed(BlockEvent.EntityPlaceEvent event) {
            heard = event;
            event.setCanceled(true);
        }
    }

    @Test
    void severalBlocksPlacedByNoPlayer() throws ReflectiveOperationException {
        var level = stone();
        var world = WorldBridge1122.wrap(level);
        var parts = List.of(BlockSnapshot.getBlockSnapshot(world, OLD), BlockSnapshot.getBlockSnapshot(world, OLD.up()));
        var event = new BlockEvent.EntityMultiPlaceEvent(parts, world.getBlockState(OLD.offset(EnumFacing.DOWN)), null);
        assertEquals(parts, event.getReplacedBlockSnapshots());
        var listener = new Listener();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            assertTrue(MinecraftForge.EVENT_BUS.post(event));
            assertSame(event, listener.heard, "a listener of the single placement hears it");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    @Test
    void theAnswersOfTheHooks() {
        assertFalse(ForgeEventFactory.canEntityUpdate(null), "nobody asked for it");
        assertEquals(3.0F, ForgeEventFactory.onLivingHeal(null, 3.0F));
        assertFalse(ForgeEventFactory.onPlayerSpawnSet(null, OLD, true));
    }
}
