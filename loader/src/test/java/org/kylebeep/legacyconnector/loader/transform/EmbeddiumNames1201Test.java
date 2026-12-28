package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Beside Embeddium the old Sodium classes a 1.20.1 mod names are Embeddium's; beside Sodium, or neither, the rows stay as they are. */
class EmbeddiumNames1201Test {
    private static final String OLD = "me/jellysquid/mods/sodium/client/", IMPL = "org/embeddedt/embeddium/impl/", API = "org/embeddedt/embeddium/api/";

    @AfterEach
    void reset() {
        Mc1201Tables.setInstalled(Set.of());
    }

    @Test
    void theOldNamesLeadToEmbeddium() {
        Mc1201Tables.setInstalled(Set.of("embeddium"));
        assertEquals(IMPL + "render/chunk/RenderSection", Mc1201Tables.classOf(OLD + "render/chunk/RenderSection"));
        assertEquals(IMPL + "render/EmbeddiumWorldRenderer", Mc1201Tables.classOf(OLD + "render/SodiumWorldRenderer"));
        assertEquals(API + "render/chunk/BlockRenderContext", Mc1201Tables.classOf(OLD + "render/chunk/compile/pipeline/BlockRenderContext"));
        assertEquals(IMPL + "render/chunk/lists/VisibleChunkCollector", Mc1201Tables.classOf(OLD + "render/chunk/lists/VisibleChunkCollector"), "its own old collector, no stand-in");
        assertEquals(IMPL + "render/chunk/ChunkUpdateType", Mc1201Tables.classOf(OLD + "render/chunk/ChunkUpdateType"));
    }

    @Test
    void anOlderVersionsStandInStays() {
        String renderer = OLD + "render/SodiumWorldRenderer", standIn = Mc1201Tables.forSource("1.19.2").classes.get(renderer);
        Mc1201Tables.setInstalled(Set.of("embeddium"));
        assertEquals(standIn, Mc1201Tables.forSource("1.19.2").classes.get(renderer));
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/SodiumWorldRenderer02", standIn);
    }

    @Test
    void noRowLeadsToSodiumBesideEmbeddium() {
        Mc1201Tables.setInstalled(Set.of("embeddium"));
        for (var row : Mc1201Tables.get().classes.entrySet()) {
            if (row.getKey().startsWith(OLD)) assertFalse(row.getValue().startsWith("net/caffeinemc/"), row.toString());
        }
    }

    @Test
    void withoutItNothingChangesAndTheTranslationsAreKeptApart() {
        String without = Mc1201Tables.fallbackRootsKey();
        assertEquals("[]", without);
        assertEquals("net/caffeinemc/mods/sodium/client/render/chunk/RenderSection", Mc1201Tables.classOf(OLD + "render/chunk/RenderSection"));
        Mc1201Tables.setInstalled(Set.of("sodium"));
        assertEquals("net/caffeinemc/mods/sodium/client/render/chunk/RenderSection", Mc1201Tables.classOf(OLD + "render/chunk/RenderSection"));
        assertEquals(without, Mc1201Tables.fallbackRootsKey());
        Mc1201Tables.setInstalled(Set.of("embeddium"));
        assertNotEquals(without, Mc1201Tables.fallbackRootsKey());
    }
}
