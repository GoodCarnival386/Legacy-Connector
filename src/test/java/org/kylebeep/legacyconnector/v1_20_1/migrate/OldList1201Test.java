package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/** The scroll bar of legacy mods' lists, and the members of 1.21.1's list the layer's mixin names. */
class OldList1201Test {
    @Test
    void theBarStandsWhereItStood() {
        assertEquals(284, OldList1201.scrollbar(320));
        assertFalse(OldList1201.old(OldList1201Test.class)); // no translated jar
    }

    @Test
    void theHookedMethodsAreThere() throws IOException {
        ClassNode node = new ClassNode();
        try (var in = OldList1201Test.class.getClassLoader().getResourceAsStream("net/minecraft/client/gui/components/AbstractSelectionList.class")) {
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG);
        }
        assertEquals("net/minecraft/client/gui/components/AbstractContainerWidget", node.superName);
        assertEquals(1, node.methods.stream().filter(m -> m.name.equals("getScrollbarPosition") && m.desc.equals("()I")).count());
        assertEquals(1, node.methods.stream().filter(m -> m.name.equals("getEntryAtPosition")
                && m.desc.equals("(DD)Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;")).count());
    }
}
