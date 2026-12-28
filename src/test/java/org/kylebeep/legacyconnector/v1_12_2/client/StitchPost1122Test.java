package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** When TextureStitchEvent.Post goes out: 1.12.2 sent it once per load, before the models were baked and ModelBakeEvent was sent. */
class StitchPost1122Test {
    private final List<String> seen = new ArrayList<>();
    private final StitchPost1122 post = new StitchPost1122(() -> seen.add("post"));

    @AfterEach
    void clear() {
        seen.clear();
    }

    @Test
    void itComesBeforeTheModelsAndOnlyOnceALoad() {
        for (int load = 0; load < 2; load++) {
            post.beforeBake(() -> seen.add("placed"));
            seen.add("bake event");
            post.atlasBuilt(() -> seen.add("placed again"));
        }
        assertEquals(List.of("placed", "post", "bake event", "placed again", "placed", "post", "bake event", "placed again"), seen);
    }

    @Test
    void anAtlasBuiltWithoutModelsStillSendsIt() {
        post.atlasBuilt(() -> seen.add("placed"));
        assertEquals(List.of("placed", "post"), seen);
    }

    @Test
    void aFaultWhilePlacingDoesNotKeepItBack() {
        post.beforeBake(() -> { throw new IllegalStateException("test"); });
        assertEquals(List.of(), seen);
        post.atlasBuilt(() -> seen.add("placed"));
        assertEquals(List.of("placed", "post"), seen);
    }

    @Test
    void aFaultWhilePostingIsRetriedAfterTheAtlasIsBuilt() {
        boolean[] fail = {true};
        StitchPost1122 retry = new StitchPost1122(() -> {
            if (fail[0]) throw new IllegalStateException("test");
            seen.add("post");
        });
        retry.beforeBake(() -> seen.add("placed"));
        fail[0] = false;
        retry.atlasBuilt(() -> seen.add("placed again"));
        assertEquals(List.of("placed", "placed again", "post"), seen);
    }
}
