package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Sodium's chunk rendering classes (lib-classes.tsv): a 1.20.1 mod that mixes into them means Sodium 0.5's, which Sodium 0.8 keeps under net/caffeinemc.
 * An older source's SodiumWorldRenderer is the stand-in with 0.2's calls (onChunkAdded), which the real class no longer has: naming the real class there
 * would break those calls, and mixins of members it lost would start to apply to it.
 */
class SodiumRenderRows1201Test {
    private static final String OLD = "me/jellysquid/mods/sodium/client/";
    private static final String NEW = "net/caffeinemc/mods/sodium/client/";
    private static final String STAND_IN = "org/kylepitcock/legacyconnector/v1_20_1/migrate/SodiumWorldRenderer02";

    @Test
    void a1201ModReachesTheRealChunkRenderer() {
        var classes = Mc1201Tables.forSource("1.20.1").classes;
        for (String c : List.of("render/SodiumWorldRenderer", "render/chunk/RenderSection", "render/chunk/RenderSectionManager",
                "render/chunk/DefaultChunkRenderer", "render/chunk/shader/ChunkShaderInterface", "gl/shader/ShaderLoader", "gl/device/CommandList")) {
            assertEquals(NEW + c, classes.get(OLD + c), c);
        }
    }

    @Test
    void anOlderModKeepsTheStandInWithTheOldCalls() {
        for (String source : List.of("1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2")) {
            assertEquals(STAND_IN, Mc1201Tables.forSource(source).classes.get(OLD + "render/SodiumWorldRenderer"), source);
        }
    }

    /** The option screen was rewritten: a row would let a mixin apply to a class without the members it names. */
    @Test
    void theRewrittenOptionScreenHasNoRow() {
        assertNull(Mc1201Tables.forSource("1.20.1").classes.get(OLD + "gui/SodiumOptionsGUI"));
    }
}
