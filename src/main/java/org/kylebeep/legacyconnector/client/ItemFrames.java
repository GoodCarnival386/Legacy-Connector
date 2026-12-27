package org.kylebeep.legacyconnector.client;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;

/** What an old mod draws in an item frame comes after the frame, as in the old renderer. */
public final class ItemFrames {
    private ItemFrames() {}

    /**
     * Draws the frame's model now. The game only collects it at this point, while old code draws at once and writes depth, for see-through places
     * too: the frame drawn later would be hidden behind them.
     */
    public static void drawFrame(MultiBufferSource buffers) {
        if (buffers instanceof MultiBufferSource.BufferSource source) source.endBatch(Sheets.solidBlockSheet());
    }
}
