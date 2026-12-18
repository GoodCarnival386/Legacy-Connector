package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The "ATM8 client gaps" rows of forward stage C reach the composed 1.19.2 tables (calls, bridges, and the stage's own mc-defaults.tsv). */
class ClientGaps1192TablesTest {
    private static final String CG = "org/kylepitcock/legacyconnector/v1_19_2/migrate/ClientGaps1192";

    @Test
    void stageCallsAreInTheChain() {
        Mc1201Tables t = Mc1201Tables.forSource("1.19.2");
        Mc1201Tables.Call p = t.calls.get("com/mojang/blaze3d/systems/RenderSystem.setProjectionMatrix(Lorg/joml/Matrix4f;)V");
        assertNotNull(p);
        assertEquals("=args", p.helper());
        Mc1201Tables.Call r = t.calls.get("net/minecraft/client/renderer/entity/ItemRenderer.renderStatic(Lnet/minecraft/world/item/ItemStack;"
                + "Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V");
        assertNotNull(r, "1.19.2 jars get the level-less renderStatic row 1.18.2 had");
        assertNotNull(t.calls.get("net/minecraft/client/gui/components/AbstractWidget.renderToolTip(Lcom/mojang/blaze3d/vertex/PoseStack;II)V@virtual"));
        assertNotNull(t.calls.get("net/minecraft/client/gui/components/AbstractWidget.renderToolTip(Lcom/mojang/blaze3d/vertex/PoseStack;II)V@special"));
        // not in the plain 1.20.1 chain
        assertTrue(Mc1201Tables.get().calls.get("com/mojang/blaze3d/systems/RenderSystem.setProjectionMatrix(Lorg/joml/Matrix4f;)V") == null);
    }

    @Test
    void stageDefaultsAndBridgesAreInTheChain() {
        Mc1201Tables t = Mc1201Tables.forSource("1.19.2");
        assertTrue(t.defaults.stream().anyMatch(d -> d.owner().equals("net/minecraft/client/gui/components/events/GuiEventListener")
                && d.name().equals("isFocused") && d.helper().equals(CG + ".isFocused")));
        assertTrue(t.defaults.stream().anyMatch(d -> d.name().equals("renderWidget") && d.helper().equals(CG + ".renderWidget")));
        assertTrue(t.bridges.stream().anyMatch(b -> b.owner().equals("net/neoforged/neoforge/client/gui/widget/ScrollPanel") && b.newName().equals("drawPanel")));
        assertTrue(Mc1201Tables.get().defaults.stream().noneMatch(d -> d.helper().startsWith(CG)));
    }
}
