package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * To 1.17 {@code CountConfiguration} was a decorator's configuration too: the mixin gives it the interface, and is in the list of mixins that apply.
 * Read from the class file, a mixin class cannot be loaded.
 */
class CountDecoratorConfiguration1171MixinTest {
    @Test
    void aCountIsADecoratorsConfiguration() throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = CountDecoratorConfiguration1171MixinTest.class.getResourceAsStream("CountDecoratorConfiguration1171Mixin.class")) {
            new ClassReader(in).accept(node, 0);
        }
        assertEquals(List.of("org/kylebeep/legacyconnector/v1_17_1/world/DecoratorConfiguration1171"), node.interfaces);
        AnnotationNode mixin = node.invisibleAnnotations.stream().filter(a -> a.desc.endsWith("/Mixin;")).findFirst().orElseThrow();
        assertEquals(List.of(Type.getObjectType("net/minecraft/world/level/levelgen/feature/configurations/CountConfiguration")), mixin.values.get(1));
        try (InputStream in = CountDecoratorConfiguration1171MixinTest.class.getResourceAsStream("/legacyconnector.mixins.json")) {
            assertTrue(new String(in.readAllBytes(), StandardCharsets.UTF_8).contains("\"CountDecoratorConfiguration1171Mixin\""));
        }
    }
}
