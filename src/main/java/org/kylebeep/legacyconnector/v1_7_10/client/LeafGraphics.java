package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockLeavesBase;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;

/**
 * The graphics level of legacy leaves. Up to 1.7.10 the game asked {@code getIcon} every time it drew a block, and told only its own leaves the level
 * ({@code RenderGlobal.loadRenderers}); a mod passed it on to its leaves from a tick handler, which runs long after the block models are baked here.
 * So leaves whose icons follow the flag are drawn per place ({@link VanillaBlockRenderers#forBlock}), and their models (items, particles) are made
 * with the player's level.
 */
public final class LeafGraphics {
    private static Boolean told;

    private LeafGraphics() {}

    /** Whether a mod block's leaf icons differ between the two levels. The flag is left as it was. */
    static boolean dependsOnGraphics(Block block) {
        if (!(block instanceof BlockLeavesBase leaves) || block.mcc$vanilla != null) return false;
        boolean was = leaves.mcc$fancy();
        try {
            for (int meta = 0; meta < 16; meta++) {
                try {
                    leaves.mcc$tellGraphics(true);
                    IIcon fancy = block.getIcon(0, meta);
                    leaves.mcc$tellGraphics(false);
                    if (block.getIcon(0, meta) != fancy) return true;
                } catch (RuntimeException | LinkageError e) {
                    // a metadata the block has no icon for
                }
            }
            return false;
        } finally {
            leaves.mcc$tellGraphics(was);
        }
    }

    private static boolean fancy() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return mc == null || mc.options == null || mc.options.graphicsMode().get() != net.minecraft.client.GraphicsStatus.FAST;
    }

    /** The game's own two leaves are told the player's level, which mods copy to theirs; again when the player changes it. */
    public static void tellGameLeaves(boolean always) {
        boolean now = fancy();
        if (!always && told != null && told == now) return;
        told = now;
        for (Block slot : org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge.vanillaSlots()) {
            if (slot instanceof BlockLeavesBase leaves) leaves.mcc$tellGraphics(now);
        }
    }

    /** Gives the leaves that follow the level the player's while their models are made; run the result to put the flags back. */
    public static Runnable asDrawn(Iterable<Block> blocks) {
        boolean now = fancy();
        List<Runnable> back = new ArrayList<>();
        for (Block block : blocks) {
            try {
                if (!dependsOnGraphics(block)) continue;
                BlockLeavesBase leaves = (BlockLeavesBase) block;
                boolean was = leaves.mcc$fancy();
                leaves.mcc$tellGraphics(now);
                back.add(() -> leaves.mcc$tellGraphics(was));
            } catch (RuntimeException | LinkageError e) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Leaves").warn("The graphics level could not be given to {}: {}", block, e.toString());
            }
        }
        return () -> back.forEach(Runnable::run);
    }
}
