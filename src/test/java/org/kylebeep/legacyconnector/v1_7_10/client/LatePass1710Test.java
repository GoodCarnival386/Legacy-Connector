package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_7_10.net.minecraftforge.client.ForgeHooksClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.client.LatePasses;

/** Pass 1 is left for after the water, and drawn then with depth writes off. */
class LatePass1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class Both extends EntityPig {
        Both() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public boolean shouldRenderInPass(int pass) {
            return true;
        }
    }

    private static List<String> drawn(boolean defer, boolean[] later) throws Exception {
        var out = new ArrayList<String>();
        var both = Allocated.of(Both.class);
        int before = ForgeHooksClient.mcc$get$renderPass();
        try (var bytes = new ByteBufferBuilder(4096)) {
            RenderContext.beginWorld(new PoseStack(), MultiBufferSource.immediate(bytes), 0, OverlayTexture.NO_OVERLAY);
            try {
                later[0] = LegacyEntityRenderer.inPasses(both, defer,
                        () -> out.add(ForgeHooksClient.mcc$get$renderPass() + (RenderContext.writesDepth() ? " writes" : " keeps")));
            } finally {
                RenderContext.resetState();
                RenderContext.end();
            }
        } finally {
            ForgeHooksClient.mcc$set$renderPass(before);
        }
        return out;
    }

    @Test
    void theSecondPassIsLeftForLater() throws Exception {
        boolean[] later = {false};
        assertEquals(List.of("0 writes"), drawn(true, later));
        assertTrue(later[0]);
    }

    @Test
    void theLatePassWritesNoDepth() throws Exception {
        boolean[] later = {false};
        var out = new ArrayList<String>();
        LatePasses.late(() -> {
            try {
                out.addAll(drawn(false, later));
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        });
        assertEquals(List.of("1 keeps"), out);
        assertFalse(later[0]);
    }

    @Test
    void whereItCannotBeKeptNothingChanges() throws Exception {
        boolean[] later = {false};
        assertEquals(List.of("0 writes", "1 writes"), drawn(false, later));
        assertFalse(later[0]);
    }
}
