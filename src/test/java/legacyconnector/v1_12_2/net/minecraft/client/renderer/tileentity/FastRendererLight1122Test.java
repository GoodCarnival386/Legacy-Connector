package legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.animation.FastTESR;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** A mod that has the dispatcher draw a tile of a fast renderer: Forge 1.12.2 drew those quads without lighting, their shade is in their colours. */
class FastRendererLight1122Test {
    @BeforeAll
    static void boot(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) {
        // the game object asks for the game folder
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(dir);
        GameForTests.boot();
    }

    @AfterEach
    void done() {
        RenderContext.end();
        RenderContext.resetState();
    }

    private static final class Tile extends TileEntity {}

    @Test
    void theQuadsAreDrawnWithoutLighting() {
        List<Boolean> lit = new ArrayList<>();
        var renderer = new FastTESR<Tile>() {
            @Override
            public void bindTexture(legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation location) {}

            @Override
            public void renderTileEntityFast(Tile te, double x, double y, double z, float partialTicks, int destroyStage, float partial, BufferBuilder buffer) {
                lit.add(RenderContext.isLightingEnabled());
            }
        };
        RenderContext.beginWorld(new PoseStack(), type -> null, 0, 0);
        RenderContext.setLighting(true);
        var dispatcher = TileEntityRendererDispatcher.instance;
        var engine = dispatcher.renderEngine;
        dispatcher.renderers.put(Tile.class, renderer);
        try {
            dispatcher.renderEngine = null;
            dispatcher.render(new Tile(), 0, 0, 0, 0.5F, -1, 1);
        } finally {
            dispatcher.renderEngine = engine;
            dispatcher.renderers.remove(Tile.class);
        }
        assertEquals(List.of(false), lit);
        assertTrue(RenderContext.isLightingEnabled(), "on again afterwards, as Forge left it");
    }
}
