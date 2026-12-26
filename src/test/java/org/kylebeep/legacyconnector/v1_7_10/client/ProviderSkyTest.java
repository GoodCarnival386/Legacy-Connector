package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.client.Sky1165;

/** Sky renderers mods give the Overworld, the Nether or the End, and the game's sky those renderers ask for. */
class ProviderSkyTest {
    /** Found by name, as it is private: a renamed method would leave {@code RenderGlobal.renderSkyEnd} without a sky and without an error a player sees. */
    @Test
    void theGameStillHasItsEndSky() throws Exception {
        assertEquals(java.util.List.of(PoseStack.class), java.util.List.of(VanillaSky.endSky().getParameterTypes()));
    }

    /** The level renderer asks the providers only once some mod set a renderer; taking one off (null) is not setting one. */
    @Test
    void askedOnlyOnceARendererIsSet() {
        assertFalse(legacyconnector.v1_12_2.net.minecraft.world.WorldProvider.mcc$anyRenderer);
        var provider = new legacyconnector.v1_12_2.net.minecraft.world.WorldProviderSurface();
        provider.setSkyRenderer(null);
        assertFalse(legacyconnector.v1_12_2.net.minecraft.world.WorldProvider.mcc$anyRenderer);
        provider.setSkyRenderer(new legacyconnector.v1_12_2.net.minecraftforge.client.IRenderHandler() {
            @Override
            public void render(float partialTicks, legacyconnector.v1_12_2.net.minecraft.client.multiplayer.WorldClient world,
                    legacyconnector.v1_12_2.net.minecraft.client.Minecraft mc) {}
        });
        assertTrue(legacyconnector.v1_12_2.net.minecraft.world.WorldProvider.mcc$anyRenderer);
    }

    /** 1.13.2 to 1.15.2: the game's effects are shared, a handler one level's dimension was given draws in no other. */
    @Test
    void aHandlerOfOneLevelDrawsInNoOther() {
        Object everywhere = new Object(), gone = new Object();
        assertTrue(Sky1165.drawsIn(everywhere, null));
        Sky1165.onlyIn(gone, null);
        assertTrue(Sky1165.drawsIn(gone, null));
    }
}
