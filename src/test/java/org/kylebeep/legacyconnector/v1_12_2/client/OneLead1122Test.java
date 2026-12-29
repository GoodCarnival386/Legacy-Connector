package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** A 1.12.2 mod's mob has one lead, the one 1.12.2 drew: 48 pieces, each of one colour, in turn light and dark. */
class OneLead1122Test {
    abstract static class Living extends EntityLiving {
        Living() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public float getEyeHeight() {
            return 1.0F;
        }
    }

    static class Holder extends Living {}

    static class Tied extends Living {
        Entity holder;

        @Override
        public Entity getLeashHolder() {
            return holder;
        }
    }

    static class Renderer extends RenderLiving<EntityLiving> {
        Renderer() {
            super(null, null, 0);
        }

        @Override
        public ResourceLocation getEntityTexture(EntityLiving entity) {
            return null;
        }

        void lead(EntityLiving entity) {
            renderLeash(entity, 0.0D, 0.0D, 0.0D, 0.0F, 1.0F);
        }
    }

    @BeforeAll
    static void bootstrap() throws Exception {
        GameForTests.boot();
    }

    @Test
    void theLeadIsStriped() throws Exception {
        Tied mob = Allocated.of(Tied.class);
        Holder holder = Allocated.of(Holder.class);
        Entity.mcc$set$posX(holder, 4.0D);
        mob.holder = holder;
        int shading = GlStateManager.activeShadeModel;
        var renderThread = com.mojang.blaze3d.systems.RenderSystem.class.getDeclaredField("renderThread"); // GL state is set on that thread only
        renderThread.setAccessible(true);
        Object other = renderThread.get(null); // another test of the same JVM may have named its own thread
        renderThread.set(null, Thread.currentThread());
        var culling = GlStateManager.cullState.cullFace; // culling reaches the graphics library, which no test has
        GlStateManager.cullState.cullFace = new GlStateManager.BooleanState(2903);
        RenderContext.Capture capture = RenderContext.beginCapture();
        try {
            Allocated.of(Renderer.class).lead(mob);
            assertEquals(96, capture.size(), "two strips of 48 triangles");
            Set<Long> colours = new HashSet<>();
            for (int i = 0; i < capture.size(); i++) {
                long first = (long) capture.get(i, 0, 5);
                for (int corner = 1; corner < 4; corner++) assertEquals(first, (long) capture.get(i, corner, 5), "piece " + i + " has one colour");
                colours.add(first);
            }
            assertEquals(2, colours.size());
            assertEquals(shading, GlStateManager.activeShadeModel, "the shading is put back");
        } finally {
            GlStateManager.cullState.cullFace = culling;
            renderThread.set(null, other);
            RenderContext.endCapture(); // off the render thread: there it sets the real depth test
        }
    }

    /** The place EntityRendererOneLead1122Mixin wraps; it is optional there, so a changed game must fail here. */
    @Test
    void theGamesRendererDrawsTheLeadInOnePlace() throws Exception {
        ClassNode renderer = new ClassNode();
        try (InputStream in = net.minecraft.client.renderer.entity.EntityRenderer.class.getResourceAsStream("EntityRenderer.class")) {
            new ClassReader(in).accept(renderer, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode n : renderer.methods.stream().filter(m -> m.name.equals("render")).findFirst().orElseThrow().instructions) {
            if (n instanceof MethodInsnNode m && m.name.equals("renderLeash")) calls.add(m.owner + " " + m.desc);
        }
        assertEquals(List.of("net/minecraft/client/renderer/entity/EntityRenderer (Lnet/minecraft/world/entity/Entity;FLcom/mojang/blaze3d/vertex/PoseStack;"
                + "Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/Entity;)V"), calls);
        assertTrue(LegacyEntityRenderer1122.class.getSuperclass() == net.minecraft.client.renderer.entity.EntityRenderer.class);
    }
}
