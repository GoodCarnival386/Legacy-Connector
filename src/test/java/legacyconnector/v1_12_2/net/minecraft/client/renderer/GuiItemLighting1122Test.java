package legacyconnector.v1_12_2.net.minecraft.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** RenderItem.setupGuiTransform of 1.8.9 to 1.12.2 sets GL_LIGHTING by the model, and renderItemIntoGUI ends with it off; the caller's setting does not count. */
class GuiItemLighting1122Test {
    @BeforeAll
    static void game() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theModelDecidesWhetherAnItemIsLit() {
        for (boolean before : new boolean[] {false, true}) {
            for (boolean isGui3d : new boolean[] {false, true}) {
                if (before) GlStateManager.enableLighting();
                else GlStateManager.disableLighting();
                boolean[] lit = {!isGui3d};
                RenderItem.mcc$guiLit(isGui3d, () -> lit[0] = GlStateManager.lightingState.currentState);
                assertEquals(isGui3d, lit[0], "3D model " + isGui3d + ", lighting before " + before);
                assertFalse(GlStateManager.lightingState.currentState, "off after the item");
            }
        }
    }
}
