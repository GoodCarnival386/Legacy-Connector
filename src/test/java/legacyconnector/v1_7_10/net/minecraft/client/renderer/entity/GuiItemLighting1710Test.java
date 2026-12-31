package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** renderItemIntoGUI of 1.7.10 leaves GL_LIGHTING as the caller has it for a block in 3D, switches it off for a flat icon and leaves it on after that one. */
class GuiItemLighting1710Test {
    @BeforeAll
    static void game() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aBlockKeepsTheCallersLightingAndAFlatIconHasNone() {
        for (boolean before : new boolean[] {false, true}) {
            for (boolean keep : new boolean[] {false, true}) {
                RenderContext.setLighting(before);
                boolean[] lit = new boolean[1];
                RenderItem.mcc$guiLit(keep, () -> lit[0] = RenderContext.isLightingEnabled());
                assertEquals(keep && before, lit[0], "keeps " + keep + ", lighting before " + before);
                assertEquals(keep ? before : true, RenderContext.isLightingEnabled(), "after it: keeps " + keep + ", lighting before " + before);
            }
        }
    }
}
