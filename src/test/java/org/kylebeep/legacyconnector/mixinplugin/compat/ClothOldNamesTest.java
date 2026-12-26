package org.kylebeep.legacyconnector.mixinplugin.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** The current Cloth Config gets the old name of its key save consumer, once; an old copy that has it keeps its own. */
class ClothOldNamesTest {
    private static ClassNode builder(String... names) {
        ClassNode c = new ClassNode();
        c.name = "b/KeyCodeBuilder";
        for (String n : names) c.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, n, "(Ljava/util/function/Consumer;)Lb/KeyCodeBuilder;", null, null));
        return c;
    }

    @Test
    void addsTheOldNameOnlyWhereItIsMissing() {
        ClassNode now = builder("setKeySaveConsumer");
        ClothOldNames.add(now);
        ClothOldNames.add(now);
        assertEquals(1, now.methods.stream().filter(m -> m.name.equals("setSaveConsumer")).count());
        ClassNode old = builder("setSaveConsumer");
        ClothOldNames.add(old);
        assertEquals(1, old.methods.size());
    }
}
