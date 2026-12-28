package org.kylebeep.legacyconnector.loader.transform.compat;

import java.util.Map;

/**
 * PACK COMPAT (Embeddium 1.0 for NeoForge 1.21.1, mod id "embeddium"): the classes of Sodium 0.5 that 1.20.1 mods mix into and call. The rows of
 * {@code lib-classes.tsv} lead to Sodium 0.8. Embeddium is a branch of 0.5 that kept these classes and their members in a package of its own, some in its
 * API, so beside it the same old names lead there. The member rows of Sodium 0.8 are keyed by its class names and so do not touch Embeddium's.
 */
public final class EmbeddiumNames1201 {
    private EmbeddiumNames1201() {}

    private static final String OLD = "me/jellysquid/mods/sodium/client/", SODIUM = "net/caffeinemc/mods/sodium/client/", OWN = "org/embeddedt/embeddium/impl/",
            API = "org/embeddedt/embeddium/api/";

    /** Old classes that are not in {@link #OWN} under the same name. */
    private static final Map<String, String> MOVED = Map.of(
            "render/SodiumWorldRenderer", OWN + "render/EmbeddiumWorldRenderer",
            "render/chunk/compile/pipeline/BlockRenderContext", API + "render/chunk/BlockRenderContext",
            "gui/options/control/Control", API + "options/control/Control",
            "gui/options/control/ControlElement", API + "options/control/ControlElement",
            "gui/options/control/CyclingControl", API + "options/control/CyclingControl",
            "gui/options/control/SliderControl", API + "options/control/SliderControl",
            "gui/options/control/TickBoxControl", API + "options/control/TickBoxControl",
            "util/Dim2i", API + "math/Dim2i");

    /** Where a row of the class table leads beside Embeddium: {@code to} itself for a class that is not Sodium's. */
    public static String target(String from, String to) {
        if (!from.startsWith(OLD)) return to;
        String name = from.substring(OLD.length());
        // the old collector is a stand-in over Sodium 0.8's; other stand-ins (an older Sodium's world renderer) find Embeddium themselves
        if (!to.startsWith(SODIUM) && !name.equals("render/chunk/lists/VisibleChunkCollector")) return to;
        String moved = MOVED.get(name);
        return moved != null ? moved : OWN + name;
    }
}
