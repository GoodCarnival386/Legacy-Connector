package org.kylebeep.legacyconnector.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.problems.LegacyProblems;

/**
 * PACK COMPAT (Sodium): a legacy block that is "air" to the game and still has a block model. The vanilla section renderer draws every state whose
 * render shape is MODEL; Sodium skips air states. Mods made such blocks by copying air's properties (force fields, beams, light panels).
 */
public final class SodiumDrawnAir {
    private SodiumDrawnAir() {
    }

    /** False for an air state of a hosted mod that the vanilla renderer would draw, so that Sodium meshes it too. */
    public static boolean skipped(boolean air, BlockState state) {
        if (!air || state.getRenderShape() != RenderShape.MODEL) return air;
        return !LegacyProblems.isLegacyNamespace(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace());
    }
}
