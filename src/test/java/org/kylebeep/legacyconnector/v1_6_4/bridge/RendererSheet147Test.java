package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** The image an entity renderer binds by path is the one its tile indices are positions in. */
class RendererSheet147Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @AfterEach
    void nothingBound() {
        RenderContext.setSheet(null);
    }

    @Test
    void aModsOwnImageIsTheSheetToo() {
        Textures152.noteSheet(this, "/amod/blocks.png");
        assertEquals("/amod/blocks.png", RenderContext.sheet());
        Textures152.noteSheet(this, "%blur%/amod/other.png");
        assertEquals("/amod/other.png", RenderContext.sheet());
        Textures152.noteSheet(this, "/terrain.png");
        assertEquals("/terrain.png", RenderContext.sheet());
    }

    @Test
    void aResourceLocationIsNoSheet() {
        Textures152.noteSheet(this, "amod:textures/entity/thing.png");
        Textures152.noteSheet(this, null);
        assertNull(RenderContext.sheet());
    }
}
