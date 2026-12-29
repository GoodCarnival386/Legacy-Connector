package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.script.Invocable;
import javax.script.ScriptEngine;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

/**
 * A 1.14.4 or 1.15.2 coremod that checks every element the jigsaw assembler is about to try (a village building that may stand once), run on the 1.21.1
 * assembler: its check is asked in the same loop, on the slot that holds the element now ({@link JsCoremods1201#ADAPTERS}).
 */
class JsCoremodJigsaw1152Test {
    private static final String POOLS = "net/minecraft/world/level/levelgen/structure/pools/";

    /** The shape of such a patch: it counts from the second {@code hasNext}, loads slot 27, and leaves the element out when the hook answers true. */
    private static String script(String slot, String hook) {
        return """
                function initializeCoreMod() {
                  return {
                    'check': {
                      'target': { 'type': 'METHOD', 'class': 'net/minecraft/world/level/levelgen/feature/structures/JigsawPlacement$Placer', 'methodName': 'tryPlacingChildren',
                        'methodDesc': '(Lnet/minecraft/world/level/levelgen/structure/PoolElementStructurePiece;Ljava/util/concurrent/atomic/AtomicReference;II)V' },
                      'transformer': function (method) {
                        var Opcodes = Java.type('org.objectweb.asm.Opcodes'), T = 'org.objectweb.asm.tree.';
                        var InsnList = Java.type(T + 'InsnList'), VarInsnNode = Java.type(T + 'VarInsnNode'), JumpInsnNode = Java.type(T + 'JumpInsnNode');
                        var LabelNode = Java.type(T + 'LabelNode'), FieldInsnNode = Java.type(T + 'FieldInsnNode'), MethodInsnNode = Java.type(T + 'MethodInsnNode');
                        var seen = 0, second = -1;
                        for (var i = 0; i < method.instructions.size() && second < 0; i++) {
                          if (method.instructions.get(i).getOpcode() === 185 && method.instructions.get(i).name == 'hasNext' && ++seen === 2) second = i;
                        }
                        var begin = method.instructions.get(second - 3), start = method.instructions.get(second + 6);
                        var add = new InsnList();
                        add.add(new LabelNode());
                        add.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        add.add(new FieldInsnNode(Opcodes.GETFIELD, 'net/minecraft/world/level/levelgen/feature/structures/JigsawPlacement$Placer', 'pieces', 'Ljava/util/List;'));
                        add.add(new VarInsnNode(Opcodes.ALOAD, SLOT));
                        add.add(new MethodInsnNode(Opcodes.INVOKESTATIC, 'mod/Hooks', 'HOOK',
                            '(Ljava/util/List;Lnet/minecraft/world/level/levelgen/feature/structures/StructurePoolElement;)Z', false));
                        add.add(new JumpInsnNode(Opcodes.IFEQ, start));
                        add.add(new JumpInsnNode(Opcodes.GOTO, begin));
                        method.instructions.insertBefore(start, add);
                        return method;
                      }
                    }
                  };
                }
                """.replace("SLOT", slot).replace("HOOK", hook);
    }

    private static MethodNode placer() throws Exception {
        try (InputStream in = JsCoremodJigsaw1152Test.class.getResourceAsStream("/" + POOLS + "JigsawPlacement$Placer.class")) {
            ClassNode n = new ClassNode();
            new ClassReader(in.readAllBytes()).accept(n, ClassReader.EXPAND_FRAMES);
            return n.methods.stream().filter(m -> m.name.equals("tryPlacingChildren")).findFirst().orElseThrow();
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> patch(String script, String version) throws Exception {
        Mc1201Tables tables = Mc1201Tables.loadChain(ForwardStage.chainFrom(version));
        ScriptEngine engine = new NashornScriptEngineFactory().getScriptEngine("--language=es6");
        engine.eval(JsCoremods1201.guarded(JsCoremods1201.convert(script, n -> n, Map.of(), tables.classes), tables.coremodTargets));
        return (Map<String, Object>) ((Map<String, Object>) ((Invocable) engine).invokeFunction("initializeCoreMod")).get("check");
    }

    private static Object run(Map<String, Object> patch, MethodNode m) {
        return ((ScriptObjectMirror) patch.get("transformer")).call(null, m);
    }

    private static List<AbstractInsnNode> code(MethodNode m) {
        List<AbstractInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i.getOpcode() >= 0) out.add(i);
        return out;
    }

    @Test
    @SuppressWarnings("unchecked")
    void theCheckIsAskedForEveryElementOfThe1211Loop() throws Exception {
        for (String version : List.of("1.14.4", "1.15.2")) {
            Map<String, Object> patch = patch(script("27", "once"), version);
            MethodNode m = placer();
            int before = code(m).size();
            Map<String, Object> target = (Map<String, Object>) patch.get("target");
            assertEquals((POOLS + "JigsawPlacement$Placer").replace('/', '.'), String.valueOf(target.get("class")));
            assertEquals(m.name + m.desc, String.valueOf(target.get("methodName")) + target.get("methodDesc"));
            assertSame(m, run(patch, m));

            List<AbstractInsnNode> code = code(m);
            assertEquals(before + 5, code.size());
            int hook = 0;
            while (!(code.get(hook) instanceof MethodInsnNode c && c.owner.equals("mod/Hooks"))) hook++;
            assertEquals("once(Ljava/util/List;L" + POOLS + "StructurePoolElement;)Z", ((MethodInsnNode) code.get(hook)).name + ((MethodInsnNode) code.get(hook)).desc);
            FieldInsnNode pieces = (FieldInsnNode) code.get(hook - 2);
            assertEquals(POOLS + "JigsawPlacement$Placer.pieces", pieces.owner + "." + pieces.name);
            VarInsnNode element = (VarInsnNode) code.get(hook - 1), stored = (VarInsnNode) code.get(hook - 4);
            assertArrayEquals(new int[] {Opcodes.ASTORE, stored.var}, new int[] {stored.getOpcode(), element.var});
            assertEquals(POOLS + "StructurePoolElement", ((TypeInsnNode) code.get(hook - 5)).desc);
            // true: on with the next element, from the test at the loop's head
            JumpInsnNode skip = (JumpInsnNode) code.get(hook + 1);
            assertEquals(Opcodes.IFNE, skip.getOpcode());
            LabelNode head = skip.label;
            AbstractInsnNode at = head;
            while (at.getOpcode() < 0) at = at.getNext();
            assertEquals("hasNext", ((MethodInsnNode) at.getNext()).name);
            assertEquals(hook - 10, code.indexOf(at));
            m.maxStack += 3;
            new Analyzer<>(new BasicVerifier()).analyze(POOLS + "JigsawPlacement$Placer", m);
        }
    }

    @Test
    void aPatchThatChecksAnotherSlotIsSkipped() throws Exception {
        MethodNode m = placer();
        int before = code(m).size();
        assertSame(m, run(patch(script("26", "once"), "1.14.4"), m));
        assertEquals(before, code(m).size());
    }

    @Test
    void aPatchThatFailsLeavesTheMethodAsItIs() throws Exception {
        MethodNode m = placer();
        int before = code(m).size();
        assertSame(m, run(patch(script("27", "once").replace("++seen === 2", "++seen === 3"), "1.15.2"), m));
        assertEquals(before, code(m).size());
    }
}
