package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/** What Minecraft 1.19.0 mods (hosted as 1.19.2) still call: a system message with a chat type key, and a remote player made with a public key. */
class Release1190Rows1192Test {
    @Test
    void theRowsAreRead() {
        Mc1201Tables tables = Mc1201Tables.forSource("1.19.2");
        Mc1201Tables.Call send = tables.calls.get("net/minecraft/server/level/ServerPlayer.m_215098_(Lnet/minecraft/network/chat/Component;Lnet/minecraft/resources/ResourceKey;)V");
        assertNotNull(send);
        assertEquals("sendSystemMessage", send.helperName());
        assertNotNull(tables.calls.get("net/minecraft/client/player/RemotePlayer.<init>(Lnet/minecraft/client/multiplayer/ClientLevel;Lcom/mojang/authlib/GameProfile;"
                + "Lnet/minecraft/world/entity/player/ProfilePublicKey;)V"));
    }
}
