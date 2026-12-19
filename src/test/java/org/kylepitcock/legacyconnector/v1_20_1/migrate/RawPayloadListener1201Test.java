package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientCommonPacketListener;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Raw packets of channels no 1.20.1 channel object owns end where Forge 1.20.1 ended them: handed to the listener's {@code handleCustomPayload} once more on
 * the game thread ({@code LegacyRawPayload.handle}), where the layer's mixins make the calls 1.20.1 mods inject at to read their raw channels.
 */
class RawPayloadListener1201Test {
    private static final ResourceLocation CHANNEL = ResourceLocation.fromNamespaceAndPath("example", "raw");

    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        // the custom payload packet classes read the registries in their static initializers
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void handleGivesTheClientListenerThePacketMarkedAsDispatched() throws Exception {
        LegacyRawPayload payload = new LegacyRawPayload(CHANNEL, new byte[] {1, 2});
        List<Boolean> seen = new ArrayList<>();
        ClientCommonPacketListener listener = (ClientCommonPacketListener) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {ClientCommonPacketListener.class}, (proxy, method, args) -> {
                    if (method.getName().equals("handleCustomPayload") && args[0] instanceof ClientboundCustomPayloadPacket p) {
                        assertSame(payload, p.payload());
                        seen.add(LegacyRawPayload.dispatched(p.payload()));
                    }
                    return null;
                });
        IPayloadContext context = (IPayloadContext) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {IPayloadContext.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "flow" -> PacketFlow.CLIENTBOUND;
                    case "listener" -> listener;
                    default -> null;
                });
        Method handle = LegacyRawPayload.class.getDeclaredMethod("handle", LegacyRawPayload.class, IPayloadContext.class);
        handle.setAccessible(true);
        handle.invoke(null, payload, context);
        assertEquals(List.of(true), seen, "the listener got the packet once, marked");
        assertFalse(LegacyRawPayload.dispatched(payload), "only while it is handed on");
    }

    @Test
    void theUnknownChannelLoggerSpeaksOncePerChannel() {
        LegacyRawPayload payload = new LegacyRawPayload(ResourceLocation.fromNamespaceAndPath("example", "once"), new byte[0]);
        assertNotSame(org.slf4j.helpers.NOPLogger.NOP_LOGGER, LegacyRawPayload.unknownChannelLogger(payload));
        assertSame(org.slf4j.helpers.NOPLogger.NOP_LOGGER, LegacyRawPayload.unknownChannelLogger(payload));
        assertEquals(payload.id(), LegacyRawPayload.idOf(payload));
    }

    @Test
    void putBackBodiesMakeTheCallsForge1201EndedThePacketAt() throws Exception {
        // Forge 1.20.1: the client warned "Unknown custom packet identifier: {}", the server asked NetworkHooks.onCustomPayload (mods' @At targets)
        assertTrue(calls("org/kylepitcock/legacyconnector/mixin/ClientPacketListenerPayload1201Mixin",
                "org/slf4j/Logger.warn(Ljava/lang/String;Ljava/lang/Object;)V"));
        assertTrue(calls("org/kylepitcock/legacyconnector/mixin/ServerPacketListenerPayload1201Mixin",
                "legacyconnector/v1_20_1/net/minecraftforge/network/NetworkHooks.onCustomPayload("
                        + "Llegacyconnector/v1_20_1/net/minecraftforge/network/ICustomPacket;Lnet/minecraft/network/Connection;)Z"));
    }

    private static boolean calls(String mixin, String call) throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = RawPayloadListener1201Test.class.getClassLoader().getResourceAsStream(mixin + ".class")) {
            assertNotNull(in, mixin);
            new ClassReader(in).accept(node, 0);
        }
        for (MethodNode m : node.methods) {
            if (!m.name.equals("handleCustomPayload")) continue;
            for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c && (c.owner + "." + c.name + c.desc).equals(call)) return true;
        }
        return false;
    }
}
