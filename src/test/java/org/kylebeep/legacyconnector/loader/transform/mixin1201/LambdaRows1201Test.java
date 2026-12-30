package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.selectors.ElementNode;
import org.spongepowered.asm.mixin.injection.selectors.MemberMatcher;

/**
 * S rows whose new method is a lambda without its number ({@code lambda$startSleepInBed$*}): Mixin's own matcher finds the lambda that makes the row's
 * call in the 1.21.1 class, whatever number the compiler gave it. An S row may keep the old call for a W row that turns it into the one 1.21.1 makes.
 */
class LambdaRows1201Test {
    @Test
    void theSelectorOfEachRowFindsTheLambdaThatMakesTheCall() throws Exception {
        int rows = 0;
        List<String> lines = Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mixin-targets.tsv"));
        for (String l : lines) {
            String[] f = l.split("\t");
            if (!f[0].equals("S") || !f[4].endsWith("$*")) continue;
            rows++;
            TargetRemap.Scoped row = TargetRemap.scopedAll(f[1], f[2], f[3], f[7]).get(0);
            Set<String> made = new HashSet<>(Set.of(row.atNew()));
            for (String w : lines) {
                String[] c = w.split("\t");
                if (c[0].equals("W") && row.atNew().equals("L" + c[1] + ";" + c[2] + c[3])) made.add("L" + c[4] + ";" + c[5] + c[6]);
            }
            ClassNode node = new ClassNode();
            try (InputStream in = LambdaRows1201Test.class.getClassLoader().getResourceAsStream(f[1] + ".class")) {
                new ClassReader(in).accept(node, 0);
            }
            assertEquals(1, callers(node, row, made).size(), l);
            // another build's number
            for (MethodNode m : node.methods) if (m.name.startsWith("lambda$")) m.name = m.name + "7";
            assertEquals(1, callers(node, row, made).size(), l);
        }
        assertTrue(rows > 0);
    }

    private static List<MethodNode> callers(ClassNode node, TargetRemap.Scoped row, Set<String> made) {
        MemberMatcher selector = MemberMatcher.parse(row.lambdaSelector(), null);
        List<MethodNode> out = new ArrayList<>();
        for (MethodNode m : node.methods) {
            if (!selector.match(ElementNode.of(node, m)).isExactMatch()) continue;
            int calls = 0;
            for (var insn : m.instructions) if (insn instanceof MethodInsnNode c && made.contains("L" + c.owner + ";" + c.name + c.desc)) calls++;
            assertTrue(calls <= 1, m.name + " makes the call once");
            if (calls == 1) out.add(m);
        }
        return out;
    }
}
