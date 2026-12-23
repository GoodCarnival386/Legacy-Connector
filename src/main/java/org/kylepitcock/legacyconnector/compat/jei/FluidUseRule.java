package org.kylepitcock.legacyconnector.compat.jei;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Whether a recipe really uses a fluid, or only moves it between containers. A placeholder fluid that stands for a family of
 * stack-dependent fluids (a potion fluid whose stacks carry the potion) is listed bare by machines that offer every fluid
 * to every container (fill and empty recipes of buckets, bottles and tanks); those generic recipes are no reason to keep the bare
 * fluid visible in JEI, a recipe that makes it from something else or turns it into something that is not a container of it is.
 */
final class FluidUseRule {
    private FluidUseRule() {}

    /** One ingredient of a recipe: the fluid itself, a fluid container (item or fluid-handling stack), or anything else. */
    enum Part { SAME_FLUID, CONTAINER, OTHER }

    /**
     * The items a recipe takes and gives back: they carry the fluid whether or not they have a tank to ask. Thermal Expansion's Fluid Transposer fills a
     * florb with every fluid there is, and a florb is a plain item with the fluid's name in its tag (#311).
     */
    static <T> Set<T> onBothSides(List<T> in, List<T> out) {
        Set<T> both = new HashSet<>(in);
        both.retainAll(out);
        return both;
    }

    /** A recipe moves the fluid between containers when every ingredient on either side is the fluid itself or a container. */
    static boolean onlyMovesBetweenContainers(List<Part> parts) {
        for (Part part : parts) if (part == Part.OTHER) return false;
        return true;
    }

    /** True when some recipe uses the fluid for something other than a container move. */
    static boolean usedBeyondContainerMoves(List<List<Part>> recipes) {
        for (List<Part> recipe : recipes) if (!onlyMovesBetweenContainers(recipe)) return true;
        return false;
    }
}
