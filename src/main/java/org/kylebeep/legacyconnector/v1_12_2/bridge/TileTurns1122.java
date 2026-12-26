package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

/**
 * The turns of a structure the game itself places (a village building, a structure block, {@code /place template}) for the 1.12.2 tile entities in it:
 * 1.12.2 called {@code mirror}, then {@code rotate} on each after it had read its data. In a chunk being generated the tile entity is only made
 * later, so its turns are kept beside its data ("LEFT_RIGHT CLOCKWISE_90", a pair for each placement) until then.
 */
public final class TileTurns1122 {
    /** The key beside a hosted tile entity's "legacy" data. */
    public static final String KEY = "legacy_turns";

    private TileTurns1122() {}

    /** {@code turns} (may be null) with one more placement; one that turns nothing adds nothing. */
    public static String add(String turns, Mirror mirror, Rotation rotation) {
        if (mirror == Mirror.NONE && rotation == Rotation.NONE) return turns;
        String turn = mirror.name() + ' ' + rotation.name();
        return turns == null || turns.isEmpty() ? turn : turns + ' ' + turn;
    }

    public static void apply(TileEntity tile, String turns) {
        if (turns == null || turns.isEmpty()) return;
        String[] names = turns.split(" ");
        try {
            for (int i = 0; i + 1 < names.length; i += 2) {
                tile.mirror(legacyconnector.v1_12_2.net.minecraft.util.Mirror.valueOf(names[i]));
                tile.rotate(legacyconnector.v1_12_2.net.minecraft.util.Rotation.valueOf(names[i + 1]));
            }
        } catch (RuntimeException | LinkageError e) {
            org.kylebeep.legacyconnector.core.degraded.LegacyCall.failed("rotate", tile, e, null);
        }
    }
}
