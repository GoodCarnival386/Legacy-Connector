package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Sodium's chunk rendering classes (lib-classes.tsv): a 1.20.1 mod that mixes into them means Sodium 0.5's, which Sodium 0.8 keeps under net/caffeinemc.
 * An older source's SodiumWorldRenderer is the stand-in with 0.2's calls (onChunkAdded), which the real class no longer has: naming the real class there
 * would break those calls, and mixins of members it lost would start to apply to it.
 */
class SodiumRenderRows1201Test {
    private static final String OLD = "me/jellysquid/mods/sodium/client/";
    private static final String NEW = "net/caffeinemc/mods/sodium/client/";
    private static final String STAND_IN = "org/kylepitcock/legacyconnector/v1_20_1/migrate/SodiumWorldRenderer02";

    @Test
    void a1201ModReachesTheRealChunkRenderer() {
        var classes = Mc1201Tables.forSource("1.20.1").classes;
        for (String c : List.of("render/SodiumWorldRenderer", "render/chunk/RenderSection", "render/chunk/RenderSectionManager",
                "render/chunk/DefaultChunkRenderer", "render/chunk/shader/ChunkShaderInterface", "gl/shader/ShaderLoader", "gl/device/CommandList", "gl/device/GLRenderDevice$ImmediateCommandList", "gui/screen/ConfigCorruptedScreen", "render/chunk/compile/pipeline/BlockRenderer")) {
            assertEquals(NEW + c, classes.get(OLD + c), c);
        }
    }

    @Test
    void anOlderModKeepsTheStandInWithTheOldCalls() {
        for (String source : List.of("1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2")) {
            assertEquals(STAND_IN, Mc1201Tables.forSource(source).classes.get(OLD + "render/SodiumWorldRenderer"), source);
        }
    }

    /** The option screen was rewritten: a row would let a mixin apply to a class without the members it names. */
    @Test
    void theRewrittenOptionScreenHasNoRow() {
        assertNull(Mc1201Tables.forSource("1.20.1").classes.get(OLD + "gui/SodiumOptionsGUI"));
    }

    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String LOCAL = "Lcom/llamalad7/mixinextras/sugar/Local;";
    private static final String RENDERER = NEW + "render/chunk/DefaultChunkRenderer";
    private static final String REGION = "L" + NEW + "render/chunk/region/RenderRegion;";
    private static final String FILL = "L" + NEW + "gl/device/MultiDrawBatch;" + REGION + "L" + NEW + "render/chunk/data/SectionRenderDataStorage;L" + NEW
            + "render/chunk/lists/ChunkRenderList;L" + NEW + "render/viewport/CameraTransform;L" + NEW + "render/chunk/terrain/TerrainRenderPass;Z";

    /** A mixin of {@code target} with one {@code @Inject(method = method)} handler, whose parameters after the callback are {@code @Local}s. */
    private static ClassNode mixin(String target, String method, String desc, int access) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "m/HookMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        MethodNode h = new MethodNode(access, "hook", desc, null, null);
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 20;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(method)), "at", new ArrayList<Object>(List.of(at))));
        h.visibleAnnotations = new ArrayList<>(List.of(inject));
        Type[] args = Type.getArgumentTypes(desc);
        int cb = 0;
        while (!args[cb].getDescriptor().equals(CI)) cb++;
        if (cb < args.length - 1) {
            @SuppressWarnings("unchecked")
            List<AnnotationNode>[] sugar = new List[args.length];
            for (int i = cb + 1; i < args.length; i++) sugar[i] = new ArrayList<>(List.of(new AnnotationNode(LOCAL)));
            h.invisibleParameterAnnotations = sugar;
        }
        n.methods.add(h);
        return n;
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.20.1"), st);
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
        return st;
    }

    private static Object selector(MethodNode m) {
        if (m.visibleAnnotations != null) for (AnnotationNode a : m.visibleAnnotations) {
            if (a.desc.endsWith("/Inject;")) return ((List<?>) a.values.get(a.values.indexOf("method") + 1)).get(0);
        }
        return null;
    }

    /** The one method that carries the injection; it must call the mod's own handler. */
    private static MethodNode injected(ClassNode n) {
        List<MethodNode> with = n.methods.stream().filter(m -> selector(m) != null).toList();
        assertEquals(1, with.size());
        return with.get(0);
    }

    private static boolean calls(MethodNode m, String name) {
        for (var i : m.instructions) if (i instanceof MethodInsnNode c && c.name.equals(name)) return true;
        return false;
    }

    /** Sodium 0.8 added a flag to the method: by its name alone Mixin fails "Invalid descriptor" and leaves the renderer half woven. */
    @Test
    void aHookOfAMethodThatGainedAFlagGetsTheNewShapeAndKeepsItsLocal() {
        ClassNode n = mixin(RENDERER, "fillCommandBuffer", "(" + FILL + CI + "I)V", Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC);
        run(n);
        MethodNode w = injected(n);
        assertEquals("fillCommandBuffer(" + FILL + "Z)V", selector(w));
        assertEquals("(" + FILL + "Z" + CI + "I)V", w.desc);
        assertTrue((w.access & Opcodes.ACC_STATIC) != 0);
        assertTrue(calls(w, "hook"));
        assertEquals(LOCAL, w.invisibleParameterAnnotations[9].get(0).desc);
        // 0.8 fills a batch once and keeps it, where the hook counted frames: the batch is emptied as render fetches it
        MethodNode e = n.methods.stream().filter(m -> m.name.equals("legacyconnector$emptyKept$getCachedBatch")).findFirst().orElseThrow();
        assertEquals("(L" + NEW + "gl/device/MultiDrawBatch;)L" + NEW + "gl/device/MultiDrawBatch;", e.desc);
        assertTrue(calls(e, "clear"));
        assertTrue(e.visibleAnnotations.get(0).values.toString().contains("render("), e.visibleAnnotations.get(0).values.toString());
    }

    @Test
    void theOtherReshapedMethodsHaveTheirRows() {
        String render = "L" + NEW + "render/chunk/ChunkRenderMatrices;L" + NEW + "gl/device/CommandList;L" + NEW + "render/chunk/lists/ChunkRenderListIterable;L" + NEW
                + "render/chunk/terrain/TerrainRenderPass;L" + NEW + "render/viewport/CameraTransform;";
        ClassNode n = mixin(RENDERER, "render", "(" + render + CI + "L" + NEW + "render/chunk/shader/ChunkShaderInterface;" + REGION + ")V", Opcodes.ACC_PRIVATE);
        run(n);
        assertEquals("render(" + render + "Z)V", selector(injected(n)));
        assertTrue(n.methods.stream().noneMatch(m -> m.name.contains("emptyKept")), "a hook of render runs every frame as it is");

        String entity = "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/RenderBuffers;Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;F"
                + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;DDDLnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;"
                + "Lnet/minecraft/world/level/block/entity/BlockEntity;";
        n = mixin(NEW + "render/SodiumWorldRenderer", "renderBlockEntity", "(" + entity + CI + ")V", Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC);
        run(n);
        assertEquals("renderBlockEntity(" + entity + "Lnet/minecraft/client/player/LocalPlayer;Lcom/llamalad7/mixinextras/sugar/ref/LocalBooleanRef;)V", selector(injected(n)));

        String info = "L" + NEW + "render/chunk/data/BuiltSectionInfo;";
        n = mixin(NEW + "render/chunk/RenderSection", "setRenderState", "(" + info + CI + ")V", Opcodes.ACC_PRIVATE);
        run(n);
        assertEquals("setRenderState(" + info + ")Z", selector(injected(n)));
        assertEquals("(" + info + CIR + ")V", injected(n).desc);
        assertTrue(calls(injected(n), "unchanged"));
    }

    /** A handler of arguments no row names stays as it is: nothing about the library is guessed. */
    @Test
    void aHookWithoutARowIsLeftAlone() {
        ClassNode n = mixin(NEW + "render/chunk/region/RenderRegion", "delete", "(L" + NEW + "gl/device/CommandList;" + CI + ")V", Opcodes.ACC_PRIVATE);
        run(n);
        assertEquals("delete", selector(injected(n)));
        assertEquals("hook", injected(n).name);
    }

    /** Sodium 0.5's ChunkShaderInterface was a class; 0.8's is an interface, which a class mixin cannot target ("target type mismatch"). */
    @Test
    void aMixinOfTheShaderInterfaceGoesOntoItsImplementation() {
        String args = "L" + NEW + "render/chunk/shader/ShaderBindingContext;L" + NEW + "render/chunk/shader/ChunkShaderOptions;";
        ClassNode n = mixin(NEW + "render/chunk/shader/ChunkShaderInterface", "<init>", "(" + args + CI + ")V", Opcodes.ACC_PRIVATE);
        run(n);
        AnnotationNode a = n.invisibleAnnotations.get(0);
        assertTrue(a.values.toString().contains(NEW + "render/chunk/shader/DefaultShaderInterface"), a.values.toString());
    }
}
