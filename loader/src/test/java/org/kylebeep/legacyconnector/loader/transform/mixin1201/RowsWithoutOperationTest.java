package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicInterpreter;

/**
 * A {@code W} row without a helper for the old operation says so with "-". A {@code @WrapOperation} of such a call is refused and reported; the dash was
 * once taken for the helper's name, and the whole jar failed to translate.
 */
class RowsWithoutOperationTest {
    private static final String OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
    private static final String CONSUMER = "com/mojang/blaze3d/vertex/VertexConsumer";
    private static final String QUAD = "(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;";

    /** Columns of the W rows of the table. */
    private static List<String[]> rows() throws IOException {
        var out = new ArrayList<String[]>();
        try (var in = TargetRemap.class.getResourceAsStream("/legacyconnector/forward/1.20.1/mixin-targets.tsv")) {
            assertNotNull(in);
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) if (line.startsWith("W\t")) out.add(line.split("\t", -1));
        }
        return out;
    }

    /** A class whose handler takes the old operands and the operation; its method 0. */
    private static ClassNode mixin(String owner, String name, String oldDesc, boolean withReceiver) {
        String desc = oldDesc.startsWith(":") ? "()" + oldDesc.substring(1) : oldDesc;
        var node = new ClassNode();
        node.version = Opcodes.V17;
        node.name = "mod/mixin/Hook";
        node.superName = "java/lang/Object";
        var handler = new MethodNode(Opcodes.ACC_PRIVATE, "hook", "(" + (withReceiver ? "L" + owner + ";" : "") + desc.substring(1, desc.indexOf(')')) + OPERATION
                + desc.substring(desc.indexOf(')')), null, null);
        handler.instructions.add(new InsnNode(Opcodes.RETURN));
        var at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "L" + owner + ";" + name + oldDesc));
        var wrap = new AnnotationNode(CallShape1201.WRAP_OPERATION);
        wrap.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("process")), "at", new ArrayList<>(List.of(at))));
        handler.visibleAnnotations = new ArrayList<>(List.of(wrap));
        node.methods.add(handler);
        return node;
    }

    private static boolean wrap(ClassNode node, String owner, String oldDesc, CallShape1201.Row row) {
        MethodNode handler = node.methods.get(0);
        return CallShape1201.wrap(node, handler, handler.visibleAnnotations.get(0), owner, oldDesc, row);
    }

    @Test
    void aWrapOfACallWithoutAnOperationIsRefused() throws IOException {
        int asked = 0;
        for (String[] f : rows()) {
            if (f.length <= 8 || !f[8].trim().equals("-")) continue;
            asked++;
            String call = f[1] + "." + f[2] + f[3];
            CallShape1201.Row row = TargetRemap.callShape(f[1], f[2], f[3]);
            assertNotNull(row, call);
            assertNull(row.operation(), call);
            assertFalse(CallShape1201.serves(CallShape1201.WRAP_OPERATION, f[3], row), call);
            for (boolean receiver : new boolean[] {true, false}) {
                ClassNode node = mixin(f[1], f[2], f[3], receiver);
                assertFalse(wrap(node, f[1], f[3], row), call);
                assertEquals(1, node.methods.size(), call);
            }
        }
        assertTrue(asked >= 7, "rows asked: " + asked);
    }

    /** The two quad calls only gained the alpha: a wrap of them keeps it, whatever else the mod passes on. */
    @Test
    void aWrapOfTheQuadCallsKeepsTheGamesAlpha() throws Exception {
        for (String desc : List.of(QUAD + "FFFIIZ)V", QUAD + "[FFFF[IIZ)V")) {
            CallShape1201.Row row = TargetRemap.callShape(CONSUMER, "putBulkData", desc);
            assertNotNull(row, desc);
            assertTrue(CallShape1201.serves(CallShape1201.WRAP_OPERATION, desc, row), desc);
            ClassNode node = mixin(CONSUMER, "putBulkData", desc, true);
            assertTrue(wrap(node, CONSUMER, desc, row), desc);
            MethodNode wrapper = node.methods.get(1);
            wrapper.maxStack = 64;
            new Analyzer<>(new BasicInterpreter()).analyze(node.name, wrapper);
            assertEquals(Type.getArgumentTypes(row.newDesc()).length + 2, Type.getArgumentTypes(wrapper.desc).length, desc);
            boolean kept = false;
            for (var insn : wrapper.instructions) if (insn instanceof MethodInsnNode c && c.owner.endsWith("/GainedCalls1201") && c.name.equals("operation")) kept = true;
            assertTrue(kept, desc);
        }
    }
}
