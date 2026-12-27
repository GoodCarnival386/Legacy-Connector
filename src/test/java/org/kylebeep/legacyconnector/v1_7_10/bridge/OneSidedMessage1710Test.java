package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.IMessage;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.degraded.Degraded;
import org.kylebeep.legacyconnector.core.network.LegacyPayload;

/** A message the mod handles on the server alone, sent to a client: FML dropped it without a word, so nothing of ours is lost. An id nobody registered is. */
class OneSidedMessage1710Test {
    public static class Note implements IMessage {
        @Override
        public void fromBytes(io.netty.buffer.ByteBuf buf) {}

        @Override
        public void toBytes(io.netty.buffer.ByteBuf buf) {}
    }

    private static final IPayloadContext AT_CLIENT = (IPayloadContext) java.lang.reflect.Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(),
            new Class<?>[] {IPayloadContext.class}, (proxy, method, args) -> null);

    private static long dropped() {
        Degraded.flushForReport();
        return Degraded.totals(Degraded.Category.PACKET_DROPPED, key -> key.contains("onesided1710"))[0];
    }

    @Test
    void onlyAnUnknownMessageIsAnError() {
        int[] handled = new int[1];
        var channel = new NetworkBridge.Channel("onesided1710");
        channel.register(5, Note.class, (IMessageHandler<Note, IMessage>) (message, context) -> null, Side.SERVER);
        long before = dropped();
        channel.handle(new LegacyPayload("1", "onesided1710", 5, new byte[0]), AT_CLIENT);
        assertEquals(before, dropped());
        channel.register(6, Note.class, (IMessageHandler<Note, IMessage>) (message, context) -> {
            handled[0]++;
            return null;
        }, Side.CLIENT);
        channel.handle(new LegacyPayload("1", "onesided1710", 6, new byte[0]), AT_CLIENT);
        assertEquals(1, handled[0]);
        channel.handle(new LegacyPayload("1", "onesided1710", 9, new byte[0]), AT_CLIENT);
        assertEquals(before + 1, dropped());
    }
}
