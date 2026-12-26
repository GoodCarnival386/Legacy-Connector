package org.kylebeep.legacyconnector.core;

import java.util.function.Predicate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the constructor of a mod's replacement for a vanilla block set: hardness, explosion resistance and light. The vanilla block keeps running, so the
 * values that differ from the replaced block's are written into it; equal ones leave the present game's (and other mods' changes) alone.
 *
 * @param resistance as an explosion asks for it (a fifth of the old field)
 */
public record SwappedNumbers(float hardness, float resistance, int light) {
    /** Writes what differs into the states {@code mine} accepts; answers what was changed, or "". A replacement that never set a number changes nothing. */
    public String write(SwappedNumbers replaced, Block modern, Predicate<BlockState> mine) {
        if (hardness == 0 && resistance == 0 && light == 0) return "";
        StringBuilder out = new StringBuilder();
        if (hardness != replaced.hardness) {
            float destroy = hardness < 0 ? -1.0F : hardness;
            for (BlockState state : modern.getStateDefinition().getPossibleStates()) if (mine.test(state)) state.destroySpeed = destroy;
            modern.properties().destroyTime = destroy;
            out.append(" hardness ").append(destroy);
        }
        if (resistance != replaced.resistance || hardness < 0 != replaced.hardness < 0) {
            float resists = hardness < 0 ? 3600000.0F : Math.max(0.0F, resistance);
            modern.explosionResistance = resists;
            modern.properties().explosionResistance = resists;
            out.append(" resistance ").append(resists);
        }
        if (light != replaced.light) {
            int shown = Math.min(15, Math.max(0, light));
            for (BlockState state : modern.getStateDefinition().getPossibleStates()) if (mine.test(state)) state.lightEmission = shown;
            out.append(" light ").append(shown);
        }
        return out.toString();
    }
}
