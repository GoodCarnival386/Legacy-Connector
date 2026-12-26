package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.NetworkManager;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketUpdateTileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySign;

/** Tile entities of a mod that count how an update packet reaches them. */
public final class PacketTile1122 {
    private PacketTile1122() {}

    public static final class Machine extends TileEntity {
        public int packets, loads;

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            loads++;
        }

        @Override
        public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
            packets++;
        }
    }

    public static final class Sign extends TileEntitySign {
        public int packets, loads;

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            loads++;
        }

        @Override
        public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
            packets++;
        }
    }
}
