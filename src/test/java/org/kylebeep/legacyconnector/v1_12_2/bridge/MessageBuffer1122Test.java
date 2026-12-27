package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;
import org.junit.jupiter.api.Test;

/** FML 1.12 handed {@code toBytes} a PacketBuffer; a mod that casts it must not crash the server's tick. */
class MessageBuffer1122Test {
    public static class Tile implements IMessage {
        @Override
        public void fromBytes(io.netty.buffer.ByteBuf buf) {}

        @Override
        public void toBytes(io.netty.buffer.ByteBuf buf) {
            buf.writeByte(7);
            ((PacketBuffer) buf).writeVarInt(300);
        }
    }

    @Test
    void aMessageIsWrittenIntoAPacketBuffer() {
        var channel = new NetworkBridge1122.Channel("buffer");
        channel.register(1, Tile.class, (IMessageHandler<Tile, IMessage>) (message, context) -> null, Side.CLIENT);
        assertArrayEquals(new byte[] {7, (byte) 0xAC, 2}, channel.payload(new Tile()).data());
    }
}
