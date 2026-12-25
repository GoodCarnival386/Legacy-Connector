package org.kylebeep.legacyconnector.core.client;

import java.util.ArrayDeque;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Draws a block again after its tile entity's description packet was handled. The packet can come many times a second for a machine that sends its
 * progress this way, so a tile gets a few rebuilds at once and then one per second; the last packet always gets one, or the block would keep showing an
 * older state until something next to it changes (#312). Client thread only.
 */
public final class DescriptionRemesh {
    private static final int WINDOW = 20, BURST = 4;

    private static final ArrayDeque<Waiting> WAITING = new ArrayDeque<>();
    private static boolean listening;

    private record Waiting(BlockEntity tile, Limit limit) {}

    private DescriptionRemesh() {}

    /** Which of a tile's packets are drawn at once and which wait for the end of the running second. */
    public static final class Limit {
        private boolean started, owed;
        private long since;
        private int used;

        /** A packet came: true = draw now. */
        boolean now(long time) {
            if (!started || time < since || time - since >= WINDOW) {
                started = true;
                since = time;
                used = 0;
            }
            return used++ < BURST;
        }

        /** Whether the second a waiting packet came in is over. */
        boolean over(long time) {
            return time < since || time - since >= WINDOW;
        }
    }

    public static void after(BlockEntity tile, Limit limit) {
        if (tile.getLevel() == null) return;
        if (limit.now(tile.getLevel().getGameTime())) {
            draw(tile);
            return;
        }
        if (limit.owed) return;
        limit.owed = true;
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        }
        WAITING.add(new Waiting(tile, limit));
    }

    private static void tick() {
        for (int i = WAITING.size(); i > 0; i--) {
            Waiting w = WAITING.poll();
            var level = w.tile.getLevel();
            if (level == null || w.tile.isRemoved() || level != net.minecraft.client.Minecraft.getInstance().level) {
                w.limit.owed = false;
            } else if (w.limit.over(level.getGameTime())) {
                w.limit.owed = false;
                draw(w.tile);
            } else {
                WAITING.add(w);
            }
        }
    }

    private static void draw(BlockEntity tile) {
        var state = tile.getBlockState();
        tile.getLevel().sendBlockUpdated(tile.getBlockPos(), state, state, 0);
    }
}
