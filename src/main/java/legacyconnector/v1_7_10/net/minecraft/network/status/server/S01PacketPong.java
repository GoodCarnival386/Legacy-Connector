package legacyconnector.v1_7_10.net.minecraft.network.status.server;

import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.network.INetHandler;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;
import legacyconnector.v1_7_10.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_7_10.net.minecraft.network.status.INetHandlerStatusClient;

/** The server's answer to a ping: the timestamp it was sent. */
public class S01PacketPong extends Packet {
    private long clientTime;

    public S01PacketPong() {
    }

    public S01PacketPong(long time) {
        this.clientTime = time;
    }

    @Override
    public void readPacketData(PacketBuffer data) throws IOException {
        clientTime = data.readLong();
    }

    @Override
    public void writePacketData(PacketBuffer data) throws IOException {
        data.writeLong(clientTime);
    }

    @Override
    public void processPacket(INetHandler handler) {
        ((INetHandlerStatusClient) handler).handlePong(this);
    }

    @Override
    public boolean hasPriority() {
        return true;
    }

    /** The time the ping was sent with. */
    public long func_149292_c() {
        return clientTime;
    }
}
