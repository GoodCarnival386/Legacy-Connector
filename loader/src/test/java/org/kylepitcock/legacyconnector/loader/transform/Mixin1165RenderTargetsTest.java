package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Mixins of Forge 1.16 render methods that 1.21.1 renamed, reshaped or dropped, as a Forge 1.16.5 mod writes them (Mojang 1.16.5 names after the jar's
 * SRG ids are renamed), run through the whole proof with the 1.16.5 chain: none is dropped.
 * <ul>
 *   <li>Forge 36's own {@code ParticleManager.renderParticles(..., ClippingHelper)} is 1.20.1's {@code ParticleEngine.render} (1.16.5 {@code mc-members.tsv}),
 *       then 1.21.1's (its M row);</li>
 *   <li>{@code InventoryScreen.renderEntityInInventory(x, y, scale, mouseX, mouseY, entity)} is 1.21.1's {@code renderEntityInInventoryFollowsMouse}
 *       (M row with {@code name=}, the old arguments rebuilt by helpers taking several new ones);</li>
 *   <li>{@code Item.getItemStackTileEntityRenderer()} is put back by the layer (E row);</li>
 *   <li>{@code GlStateManager._drawArrays}, which every buffer draw of 1.16 ended in, is 1.21.1's {@code _drawElements} (a removed method followed
 *       through an M row with {@code name=}).</li>
 * </ul>
 */
class Mixin1165RenderTargetsTest implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String ENTITY = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String PARTICLES_1165 = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"
            + "Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V";

    private static ClassNode mixin(String name, String target) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static MethodNode handler(ClassNode n, int access, String name, String desc, String selector, String at, String atTarget) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        m.instructions.add(new InsnNode(RETURN));
        int locals = (access & ACC_STATIC) != 0 ? 0 : 1;
        for (Type t : Type.getArgumentTypes(desc)) locals += t.getSize();
        m.maxLocals = locals;
        m.maxStack = 1;
        AnnotationNode a = new AnnotationNode(INJECT);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector))));
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(List.of("value", at));
        if (atTarget != null) {
            point.values.add("target");
            point.values.add(atTarget);
        }
        a.values.add("at");
        a.values.add(new ArrayList<Object>(List.of(point)));
        if (selector.startsWith("getItemStack")) {
            a.values.add("cancellable");
            a.values.add(Boolean.TRUE);
        }
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        return st;
    }

    @SuppressWarnings("unchecked")
    private static String selector(MethodNode m) {
        for (AnnotationNode a : m.invisibleAnnotations) {
            if (!a.desc.equals(INJECT)) continue;
            return (String) ((List<Object>) a.values.get(a.values.indexOf("method") + 1)).get(0);
        }
        return null;
    }

    private static MethodNode find(ClassNode n, String name) {
        for (MethodNode m : n.methods) if (m.name.equals(name)) return m;
        return null;
    }

    private static long calls(MethodNode m, String name) {
        long c = 0;
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode mi && mi.name.equals(name)) c++;
        return c;
    }

    @Test
    void forgesRenderParticlesIsTheRenderOf121() {
        ClassNode n = mixin("m/ParticlesMixin", "net/minecraft/client/particle/ParticleEngine");
        String desc = PARTICLES_1165.substring(0, PARTICLES_1165.length() - 2) + CI + ")V";
        handler(n, ACC_PRIVATE, "onRender", desc, "renderParticles" + PARTICLES_1165, "INVOKE", "Ljava/util/Map;keySet()Ljava/util/Set;");
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "the inject stays");
        assertEquals(0, st.repair.atDropped, "the point stays");
        MethodNode w = find(n, "onRender$mcc1201");
        assertNotNull(w, "a 1.21.1-shaped wrapper");
        assertEquals("render(Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;"
                + "Ljava/util/function/Predicate;)V", selector(w));
    }

    /** Both handlers of the old method follow it to the same new one, whether they read the old arguments or not (begin and end stay paired). */
    @Test
    void renderEntityInInventoryIsFollowsMouseWithTheOldArguments() {
        ClassNode n = mixin("m/InventoryMixin", "net/minecraft/client/gui/screens/inventory/InventoryScreen");
        String old = "(IIIFF" + ENTITY + CI + ")V";
        handler(n, ACC_PRIVATE | ACC_STATIC, "pre", old, "renderEntityInInventory", "HEAD", null);
        handler(n, ACC_PRIVATE | ACC_STATIC, "post", old, "renderEntityInInventory", "RETURN", null);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "both injects stay");
        for (String h : new String[] {"pre", "post"}) {
            MethodNode w = find(n, h + "$mcc1201");
            assertNotNull(w, h + ": a 1.21.1-shaped wrapper");
            assertEquals("(Lnet/minecraft/client/gui/GuiGraphics;IIIIIFFF" + ENTITY + CI + ")V", w.desc);
            assertEquals("renderEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphics;IIIIIFFF" + ENTITY + ")V", selector(w));
            assertEquals(1, calls(w, "centre"));
            assertEquals(1, calls(w, "feet"));
            assertEquals(2, calls(w, "towards"));
            for (AbstractInsnNode i : w.instructions)
                if (i instanceof MethodInsnNode mi && mi.name.equals("feet")) assertEquals("(IIIF" + ENTITY + ")I", mi.desc);
        }
    }

    @Test
    void itemGetItemStackTileEntityRendererIsPutBack() {
        ClassNode n = mixin("m/ItemMixin", "net/minecraft/world/item/Item");
        handler(n, ACC_PUBLIC, "renderer", "(" + CIR + ")V", "getItemStackTileEntityRenderer", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "the inject stays");
    }

    @Test
    void drawArraysIsDrawElements() {
        ClassNode n = mixin("m/GlMixin", "com/mojang/blaze3d/platform/GlStateManager");
        handler(n, ACC_PRIVATE | ACC_STATIC, "afterDraw", "(III" + CI + ")V", "_drawArrays", "RETURN", null);
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped, "the inject stays");
        MethodNode w = find(n, "afterDraw$mcc1201");
        assertNotNull(w, "a 1.21.1-shaped wrapper");
        assertEquals("(IIIJ" + CI + ")V", w.desc);
        assertEquals("_drawElements(IIIJ)V", selector(w));
        assertEquals(1, calls(w, "zeroInt"));
    }
}
