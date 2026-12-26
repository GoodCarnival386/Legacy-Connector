package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.network.NetworkManager;
import legacyconnector.v1_7_10.net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityBeacon;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityCommandBlock;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityFlowerPot;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityMobSpawner;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntitySkull;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.TileEntityBridge;

/**
 * A mod's tile entity that extends one of the game's tells the clients what it holds, as 1.7.10's class did (numbers 1 to 5 read from the bytecode of
 * their getDescriptionPacket and of NetHandlerPlayClient.handleUpdateTileEntity).
 */
class OwnTilePackets1710Test {
    public static class Spawner extends TileEntityMobSpawner { }
    public static class Commands extends TileEntityCommandBlock { }
    public static class Beacon extends TileEntityBeacon { }
    public static class Pot extends TileEntityFlowerPot { }

    public static class Head extends TileEntitySkull {
        int asked;

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
            asked++;
        }
    }

    public static class Heads extends Block {
        public Heads() {
            super(Material.rock);
        }

        @Override
        public boolean hasTileEntity(int meta) {
            return true;
        }

        @Override
        public TileEntity createTileEntity(World world, int meta) {
            return new Head();
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static S35PacketUpdateTileEntity packet(TileEntity tile) {
        tile.xCoord = 3;
        tile.yCoord = 64;
        tile.zCoord = -5;
        var packet = (S35PacketUpdateTileEntity) tile.getDescriptionPacket();
        assertEquals(64, packet.getY());
        assertTrue(tile.mcc$loadsPacket(packet.getTileEntityType()));
        assertFalse(tile.mcc$loadsPacket(0));
        return packet;
    }

    @Test
    void eachKindHasItsNumber() {
        assertEquals(1, packet(new Spawner()).getTileEntityType());
        assertFalse(packet(new Spawner()).getNbtCompound().hasKey("SpawnPotentials"));
        assertEquals(2, packet(new Commands()).getTileEntityType());
        assertEquals(3, packet(new Beacon()).getTileEntityType());
        var head = new Head();
        head.setSkullRotation(7);
        assertEquals(4, packet(head).getTileEntityType());
        assertEquals(7, packet(head).getNbtCompound().getByte("Rot"));
        assertEquals(5, packet(new Pot()).getTileEntityType());
    }

    @Test
    void theClientReadsItBackItself() throws ReflectiveOperationException {
        var modern = (net.minecraft.world.level.block.Block) LegacyBlockCore.create(new Heads());
        var type = TileEntityBridge.class.getDeclaredField("type");
        type.setAccessible(true);
        Object before = type.get(null);
        type.set(null, net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(LegacyBlockEntity::new, modern).build(null));
        try {
            var host = new LegacyBlockEntity(new BlockPos(3, 64, -5), modern.defaultBlockState());
            var head = new Head();
            host.replaceLegacy(head);
            CompoundTag tag = new CompoundTag();
            tag.putInt("mcc$type", 4);
            tag.putByte("Rot", (byte) 7);
            host.handleUpdateTag(tag, null);
            assertEquals(7, head.getSkullRotation());
            assertEquals(0, head.asked, "the tile is not asked about the game's own packet");
            tag.putInt("mcc$type", 9);
            tag.putByte("Rot", (byte) 2);
            host.handleUpdateTag(tag, null);
            assertEquals(1, head.asked, "a mod's own number is the tile's business");
            assertEquals(7, head.getSkullRotation());
        } finally {
            type.set(null, before);
        }
    }
}
