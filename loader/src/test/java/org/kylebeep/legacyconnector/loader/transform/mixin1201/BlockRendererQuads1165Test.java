package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** A Forge 36 redirect of getQuads in renderModelSmooth that captures the method's arguments goes into the 1.21.1 overload that makes the call. */
class BlockRendererQuads1165Test {
    private static final String MODEL = "net/minecraft/client/resources/model/BakedModel";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String QUADS = "(" + STATE + "Lnet/minecraft/core/Direction;Lnet/minecraft/util/RandomSource;";
    private static final String DATA = "Lnet/neoforged/neoforge/client/model/data/ModelData;";
    private static final String HEAD = "Lnet/minecraft/world/level/BlockAndTintGetter;L" + MODEL + ";" + STATE + "Lnet/minecraft/core/BlockPos;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;JI";
    private static final String DELEGATOR = "(" + HEAD + ")V";
    private static final String HOLDER = "(" + HEAD + DATA + "Lnet/minecraft/client/renderer/RenderType;)V";

    @Test
    void theOverloadThatMakesTheCallTakesTheRedirect() {
        ClassNode node = new ClassNode();
        node.name = "mod/TheMixin";
        String target = "L" + MODEL + ";getQuads" + QUADS + DATA + ")Ljava/util/List;";
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", target));
        AnnotationNode redirect = new AnnotationNode(CallShape1201.REDIRECT);
        redirect.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("renderModelSmooth")), "remap", false, "at", at));
        MethodNode handler = new MethodNode(Opcodes.ACC_PRIVATE, "cut", "(L" + MODEL + ";" + QUADS.substring(1) + DATA + HEAD + DATA + ")Ljava/util/List;", null, null);
        handler.visibleAnnotations = new ArrayList<>(List.of(redirect));
        node.methods.add(handler);
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return true; }
            public Lookup methods(String owner, String name) {
                if (name.startsWith("renderModel")) return new Lookup(List.of(), List.of(), true);
                List<String> declared = name.equals("tesselateWithAO") ? List.of(DELEGATOR, HOLDER)
                        : List.of(QUADS + ")Ljava/util/List;", QUADS + DATA + "Lnet/minecraft/client/renderer/RenderType;)Ljava/util/List;");
                return new Lookup(declared, declared, true);
            }
            public Boolean isStatic(String owner, String name, String d) { return false; }
            public Boolean hasField(String owner, String name) { return false; }
        };
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of("net/minecraft/client/renderer/block/ModelBlockRenderer"), idx, java.util.Map.of(), counts);
        StringBuilder seen = new StringBuilder().append(counts.notes).append(" handlers=");
        for (MethodNode m : node.methods) {
            seen.append(' ').append(m.name).append(m.desc);
            if (m.visibleAnnotations != null) for (AnnotationNode a : m.visibleAnnotations) seen.append(a.values);
        }
        seen.append(" at=").append(at.values);
        assertEquals("[tesselateWithAO" + HOLDER + "]", String.valueOf(redirect.values.get(1)), seen.toString());
    }
}
