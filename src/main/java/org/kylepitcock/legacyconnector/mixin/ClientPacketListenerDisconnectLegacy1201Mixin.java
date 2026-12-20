package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 1.20.1's {@code ClientPacketListener.onDisconnect(Component)} cleared the level and showed the disconnect screen, built over a new
 * {@code JoinMultiplayerScreen} when no other screen was waiting; 1.21.1 does it in {@code ClientCommonPacketListenerImpl.onDisconnect(DisconnectionDetails)}.
 * Both are put back here ({@code E} rows of {@code forward/1.20.1/mixin-targets.tsv}): the 1.21.1 method asks the 1.20.1 one, which does the inherited
 * work first and then builds that screen where 1.20.1 built it, so a mod's injection there (showing a screen of its own and cancelling) finds the level
 * cleared, as it did. Without one the screen built there goes unused.
 */
@Mixin(value = ClientPacketListener.class, priority = 100)
public abstract class ClientPacketListenerDisconnectLegacy1201Mixin extends ClientCommonPacketListenerImpl {
    @Unique
    private DisconnectionDetails legacyconnector$details;

    protected ClientPacketListenerDisconnectLegacy1201Mixin(Minecraft minecraft, Connection connection, CommonListenerCookie cookie) {
        super(minecraft, connection, cookie);
    }

    @Override
    public void onDisconnect(DisconnectionDetails details) {
        this.legacyconnector$details = details;
        try {
            this.onDisconnect(details.reason());
        } finally {
            this.legacyconnector$details = null;
        }
    }

    public void onDisconnect(Component reason) {
        DisconnectionDetails details = this.legacyconnector$details != null ? this.legacyconnector$details : new DisconnectionDetails(reason);
        super.onDisconnect(details);
        if (this.postDisconnectScreen == null) {
            new JoinMultiplayerScreen(new TitleScreen());
        }
    }
}
