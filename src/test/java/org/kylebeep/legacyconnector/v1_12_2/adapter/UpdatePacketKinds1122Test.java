package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketUpdateTileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.PacketTile1122;

/** The 1.12.2 client loaded an update packet itself only for the game's own tile entities, each by its type; a mod's got the packet. */
class UpdatePacketKinds1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theTypeAloneDoesNotDecide() {
        var packet = new SPacketUpdateTileEntity(new BlockPos(1, 2, 3), 1, new NBTTagCompound());
        var machine = new PacketTile1122.Machine();
        machine.mcc$take(null, packet);
        assertEquals("1 0", machine.packets + " " + machine.loads);
        var sign = new PacketTile1122.Sign();
        sign.mcc$take(null, packet);
        assertEquals("1 0", sign.packets + " " + sign.loads);
        sign.setPos(new BlockPos(1, 2, 3));
        var own = sign.getUpdatePacket();
        assertEquals(9, own.getTileEntityType());
        sign.mcc$take(null, own);
        assertEquals("1 1", sign.packets + " " + sign.loads);
    }
}
