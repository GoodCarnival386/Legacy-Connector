package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

class ClientExtensionsOffServerTest {
    private static final String ITEM = "net/neoforged/neoforge/client/extensions/common/IClientItemExtensions";
    private static final String BLOCK = "net/neoforged/neoforge/client/extensions/common/IClientBlockExtensions";

    private static ClassNode of(String... interfaces) {
        ClassNode node = new ClassNode();
        node.name = "a/B";
        node.interfaces = List.of(interfaces);
        return node;
    }

    @Test
    void anExtensionInterfaceIsMarkedClientOnly() {
        ClassNode node = of("java/lang/Runnable", ITEM);
        Mc1201Migration.clientExtensionsOffServer(node);
        AnnotationNode mark = node.visibleAnnotations.get(0);
        assertEquals("Lnet/neoforged/api/distmarker/OnlyIn;", mark.desc);
        assertEquals(Type.getObjectType(ITEM), mark.values.get(3));
    }

    @Test
    void severalMarksShareTheContainer() {
        ClassNode node = of(ITEM, BLOCK);
        Mc1201Migration.clientExtensionsOffServer(node);
        assertEquals(1, node.visibleAnnotations.size());
        AnnotationNode all = node.visibleAnnotations.get(0);
        assertEquals("Lnet/neoforged/api/distmarker/OnlyIns;", all.desc);
        assertEquals(2, ((List<?>) all.values.get(1)).size());
    }

    @Test
    void otherClassesAreLeftAlone() {
        ClassNode node = of("java/lang/Runnable");
        Mc1201Migration.clientExtensionsOffServer(node);
        assertNull(node.visibleAnnotations);
    }
}
