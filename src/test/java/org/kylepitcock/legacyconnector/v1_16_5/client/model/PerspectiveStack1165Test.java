package org.kylepitcock.legacyconnector.v1_16_5.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Proxy;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Forge 36-40 ran handlePerspective on a fresh stack and multiplied a pushed pose into the caller's; 1.21.1 hands over its own stack. */
class PerspectiveStack1165Test {
    /** A legacy model as the layer leaves it: the Forge 36 method beside the 1.21.1 one (here the 1.21.1 call pushes, as the bridged method does). */
    static class LegacyModel implements BakedModel {
        @Override
        public java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> getQuads(net.minecraft.world.level.block.state.BlockState state,
                net.minecraft.core.Direction side, net.minecraft.util.RandomSource random) {
            return java.util.List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return false;
        }

        @Override
        public boolean isGui3d() {
            return false;
        }

        @Override
        public boolean usesBlockLight() {
            return false;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public net.minecraft.client.renderer.texture.TextureAtlasSprite getParticleIcon() {
            return null;
        }

        @Override
        public net.minecraft.client.renderer.block.model.ItemOverrides getOverrides() {
            return null;
        }

        public BakedModel handlePerspective(ItemDisplayContext context, PoseStack pose) {
            pose.pushPose();
            pose.translate(1, 2, 3);
            return this;
        }
    }

    private static BakedModel modern() {
        return (BakedModel) Proxy.newProxyInstance(BakedModel.class.getClassLoader(), new Class<?>[] {BakedModel.class}, (p, m, a) -> null);
    }

    @Test
    void aLegacyModelsPushedPoseIsFoldedIntoTheCallersStack() {
        LegacyModel model = new LegacyModel();
        assertTrue(PerspectiveStack1165.legacy(model.getClass()));
        PoseStack pose = new PoseStack();
        PerspectiveStack1165.apply(model, pose, stack -> model.handlePerspective(ItemDisplayContext.GUI, stack));
        assertTrue(pose.clear(), "the caller's stack keeps its depth");
        assertEquals(new Vector3f(1, 2, 3), pose.last().pose().getTranslation(new Vector3f()));
    }

    @Test
    void aModernModelRunsOnTheCallersStack() {
        BakedModel model = modern();
        assertFalse(PerspectiveStack1165.legacy(model.getClass()));
        PoseStack pose = new PoseStack();
        PerspectiveStack1165.apply(model, pose, stack -> {
            stack.translate(4, 0, 0);
            return model;
        });
        assertEquals(new Vector3f(4, 0, 0), pose.last().pose().getTranslation(new Vector3f()));
    }

    @Test
    void everyLegacyPerspectiveLeavesTheCallersStackBalanced() {
        LegacyModel model = new LegacyModel();
        for (ItemDisplayContext context : ItemDisplayContext.values()) {
            PoseStack pose = new PoseStack();
            pose.pushPose();
            // a model pushing several poses (a wrapper around a wrapper), or none
            PerspectiveStack1165.apply(model, pose, stack -> {
                model.handlePerspective(context, stack);
                if (context.ordinal() % 2 == 0) model.handlePerspective(context, stack);
                return model;
            });
            pose.popPose();
            assertTrue(pose.clear(), "balanced for " + context);
            PerspectiveStack1165.apply(model, pose, stack -> model);
            assertTrue(pose.clear(), "nothing pushed, nothing folded for " + context);
        }
    }
}
