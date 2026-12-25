package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityBeaconRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntitySignRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySign;
import org.junit.jupiter.api.Test;

/** Which renderers bound to the sign's tile entity stand for the game's: a mod's, on a base that draws the sign for its super call. */
class ReplacedSignRendererTest {
    private static final Set<Class<?>> DRAWING = Set.of(TileEntitySpecialRenderer.class, TileEntitySignRenderer.class);

    static class Picture extends TileEntitySignRenderer {}

    static class LargerPicture extends Picture {}

    static class Own extends TileEntitySpecialRenderer<TileEntitySign> {}

    static class OnAnotherBase extends TileEntityBeaconRenderer {}

    @Test
    void aModsRendererReplacesTheGames() {
        assertTrue(ReplacedSignRenderer.replaces(Picture.class, DRAWING));
        assertTrue(ReplacedSignRenderer.replaces(LargerPicture.class, DRAWING));
        assertTrue(ReplacedSignRenderer.replaces(Own.class, DRAWING));
    }

    @Test
    void theLayersOwnAndABaseThatDrawsNoSignDoNot() {
        assertFalse(ReplacedSignRenderer.replaces(TileEntitySignRenderer.class, DRAWING));
        assertFalse(ReplacedSignRenderer.replaces(OnAnotherBase.class, DRAWING));
        assertFalse(ReplacedSignRenderer.replaces(null, DRAWING));
    }
}
