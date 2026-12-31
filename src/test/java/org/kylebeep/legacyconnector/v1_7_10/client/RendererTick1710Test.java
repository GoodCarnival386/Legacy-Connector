package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The fields 1.7.10's renderer counted up each tick, which mods read for rain, snow and fog of their own. */
class RendererTick1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void set(GameRenderer game, String name, Object value) throws Exception {
        var f = GameRenderer.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(game, value);
    }

    private static float of(EntityRenderer renderer, String name) throws Exception {
        var f = EntityRenderer.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.getFloat(renderer);
    }

    @Test
    void theTicksAndTheBossSkyAreTheGames() throws Exception {
        EntityRenderer renderer = Allocated.of(EntityRenderer.class);
        GameRenderer game = Allocated.of(GameRenderer.class);
        set(game, "confusionAnimationTick", 77);
        set(game, "darkenWorldAmount", 0.4F);
        set(game, "darkenWorldAmountO", 0.35F);
        renderer.mcc$tick(1.0F, 12, game);
        assertEquals(77, renderer.rendererUpdateCount);
        assertEquals(0.4F, of(renderer, "bossColorModifier"));
        assertEquals(0.35F, of(renderer, "bossColorModifierPrev"));
    }

    @Test
    void theFogFollowsTheLightAtTheEyes() throws Exception {
        EntityRenderer renderer = Allocated.of(EntityRenderer.class);
        GameRenderer game = Allocated.of(GameRenderer.class);
        renderer.mcc$tick(0.5F, 8, game);
        // 0.5 * (1 - 8 / 16) + 8 / 16 = 0.75, a tenth of the way each tick
        assertEquals(0.075F, of(renderer, "fogColor1"), 1.0E-6F);
        assertEquals(0.0F, of(renderer, "fogColor2"));
        renderer.mcc$tick(0.5F, 8, game);
        assertEquals(0.075F, of(renderer, "fogColor2"), 1.0E-6F);
        for (int i = 0; i < 200; i++) renderer.mcc$tick(0.5F, 32, game);
        assertEquals(1.0F, of(renderer, "fogColor1"), 1.0E-4F, "16 chunks were the farthest view");
    }
}
