package org.kylebeep.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.LambdaPrints;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.selectors.ElementNode;
import org.spongepowered.asm.mixin.injection.selectors.ITargetSelector;
import org.spongepowered.asm.mixin.injection.selectors.TargetSelector;

/** A hook into a numbered lambda finds that lambda in the loaded class by what it does, whatever number this build gave it, or is refused. */
class LambdaSelectorTest {
    private static final String PROPERTIES = "net/minecraft/client/renderer/item/ItemProperties", ROD = "lambda$static$18";

    private static ClassNode game(String name) throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = LambdaSelectorTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        return node;
    }

    /** What the loader writes for a hook into {@code lambda}, without the selector's name and parentheses. */
    private static String pinned(String target, String lambda) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(lambda))));
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "hook", "()V", null, null);
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        ClassNode mixin = new ClassNode();
        mixin.name = "mod/mixin/Hook";
        mixin.methods.add(h);
        assertEquals(1, LambdaPrints.pin(mixin, List.of(target)), lambda);
        String now = String.valueOf(((List<?>) a.values.get(1)).get(0));
        assertTrue(now.startsWith(LambdaPrints.SELECTOR + "(") && now.endsWith(")"), now);
        return now.substring(LambdaPrints.SELECTOR.length() + 1, now.length() - 1);
    }

    private static void renumber(ClassNode node, int by) {
        for (MethodNode m : node.methods) {
            if (!m.name.startsWith("lambda$static$")) continue;
            m.name = "lambda$static$" + (Integer.parseInt(m.name.substring("lambda$static$".length())) + by);
        }
    }

    @Test
    void bothSidesReadABodyAlike() throws Exception {
        int lambdas = 0;
        for (String c : List.of(PROPERTIES, "net/minecraft/client/renderer/GameRenderer", "net/minecraft/client/Minecraft", "net/minecraft/server/level/ChunkMap")) {
            for (MethodNode m : game(c).methods) {
                assertEquals(LambdaPrints.print(m), LambdaSelector.print(m), c + "." + m.name);
                if (m.name.startsWith("lambda$")) lambdas++;
            }
        }
        assertTrue(lambdas > 60, "lambdas read: " + lambdas);
    }

    @Test
    void everyLambdaOfTheItemPropertiesIsFoundAgainUnderAnotherNumber() throws Exception {
        ClassNode node = game(PROPERTIES);
        List<String> names = new ArrayList<>();
        for (MethodNode m : node.methods) if (m.name.startsWith("lambda$static$")) names.add(m.name);
        assertTrue(names.contains(ROD));
        for (String name : names) assertEquals(name, LambdaSelector.choose(node.methods, pinned(PROPERTIES, name)));
        renumber(node, 3);
        for (String name : names) {
            String now = "lambda$static$" + (Integer.parseInt(name.substring("lambda$static$".length())) + 3);
            assertEquals(now, LambdaSelector.choose(node.methods, pinned(PROPERTIES, name)));
        }
    }

    @Test
    void aLambdaThatIsNotThereIsNotReplacedByTheOneWithItsNumber() throws Exception {
        String rod = pinned(PROPERTIES, ROD);
        ClassNode node = game(PROPERTIES);
        node.methods.removeIf(m -> m.name.equals(ROD));
        renumber(node, 1); // the lambda before it now has its number
        assertTrue(node.methods.stream().anyMatch(m -> m.name.equals(ROD)));
        assertNull(LambdaSelector.choose(node.methods, rod));
    }

    @Test
    void theOnlyLambdaOfItsShapeIsTakenWithAnotherBody() throws Exception {
        String c = "net/minecraft/client/renderer/GameRenderer";
        String pick = pinned(c, "lambda$pick$57");
        ClassNode node = game(c);
        for (MethodNode m : node.methods) {
            if (!m.name.equals("lambda$pick$57")) continue;
            m.name = "lambda$pick$60";
            m.instructions.insert(new InsnNode(Opcodes.ICONST_5));
        }
        assertEquals("lambda$pick$60", LambdaSelector.choose(node.methods, pick));
    }

    @Test
    void mixinReadsTheSelectorAndMatchesOneMethod() throws Exception {
        LambdaSelector.register();
        LambdaSelector.register(); // every config of the layer loads the plugin
        ITargetSelector selector = TargetSelector.parse(LambdaPrints.SELECTOR + "(" + pinned(PROPERTIES, ROD) + ")", null).validate().attach(null);
        assertTrue(selector instanceof LambdaSelector, String.valueOf(selector));
        ClassNode node = game(PROPERTIES);
        List<String> hit = new ArrayList<>();
        for (MethodNode m : node.methods) if (selector.match(ElementNode.of(node, m)).isExactMatch()) hit.add(m.name);
        assertEquals(List.of(ROD), hit);
    }
}
