package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.MethodNode;

/** A value handler that captures only parameters 1.21.1 left in front needs no wrapper (the enchantment list's level and stack). */
class KeptCapture1201Test {
    private static final String OLD = "(ILjava/lang/String;Z)Ljava/util/List;";
    private static final String NOW = "(ILjava/lang/String;Ljava/util/stream/Stream;)Ljava/util/List;";

    private static MethodNode handler(String desc) {
        return new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "h", desc, null, null);
    }

    @Test
    void onlyTheUnchangedLeadingParameters() {
        assertTrue(InjectionRepair.keepsCaptured(handler("(Ljava/util/List;ILjava/lang/String;)Ljava/util/List;"), OLD, NOW));
        assertTrue(InjectionRepair.keepsCaptured(handler("(Ljava/util/List;I)Ljava/util/List;"), OLD, NOW));
        assertFalse(InjectionRepair.keepsCaptured(handler("(Ljava/util/List;ILjava/lang/String;Z)Ljava/util/List;"), OLD, NOW));
        assertFalse(InjectionRepair.keepsCaptured(handler("(Ljava/util/List;Ljava/lang/String;)Ljava/util/List;"), OLD, NOW));
        assertFalse(InjectionRepair.keepsCaptured(handler("(Ljava/util/List;)Ljava/util/List;"), OLD, NOW));
    }
}
