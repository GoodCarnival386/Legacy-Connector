package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.realmsclient.dto.RealmsServer;
import com.mojang.util.UndashedUuid;
import net.minecraft.Util;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.resources.ResourceLocation;

/** Client-side 1.20.1 members 1.21.1 removed or reshaped, answered with the 1.21.1 equivalent (forward/1.20.1/mc-calls.tsv). */
public final class CallGapsClient1201 {
    private CallGapsClient1201() {}

    /**
     * 1.20.1 {@code RealmsServer.ownerUUID} was the string of the Realms answer (undashed; empty when absent), 1.21.1 parses it into a UUID.
     * Mods key files on it, so it answers the same string.
     */
    public static String realmsOwnerUuid(RealmsServer server) {
        return server.ownerUUID == null || Util.NIL_UUID.equals(server.ownerUUID) ? "" : UndashedUuid.toString(server.ownerUUID);
    }

    /** 1.20.1 {@code new ImageWidget(width, height, texture)}: the whole texture drawn at that size (1.21.1's texture widget, texture size = widget size). */
    public static ImageWidget imageWidget(int width, int height, ResourceLocation texture) {
        return ImageWidget.texture(width, height, texture, width, height);
    }

    /** 1.20.1 {@code new ImageWidget(x, y, width, height, texture)}. */
    public static ImageWidget imageWidget(int x, int y, int width, int height, ResourceLocation texture) {
        ImageWidget widget = imageWidget(width, height, texture);
        widget.setPosition(x, y);
        return widget;
    }
}
