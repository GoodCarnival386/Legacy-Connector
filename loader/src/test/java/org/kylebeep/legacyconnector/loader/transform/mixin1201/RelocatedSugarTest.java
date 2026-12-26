package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RelocatedSugarTest {
    /** A library may carry MixinExtras under a package of its own (magiclib): its @Local and @Share mean what the usual ones do. */
    @Test
    void sugarOfARelocatedMixinExtrasIsSugar() {
        assertEquals("Local;", TargetRemap.sugarName("Lcom/llamalad7/mixinextras/sugar/Local;"));
        assertEquals("Share;", TargetRemap.sugarName("Ltop/example/libs/com/llamalad7/mixinextras/sugar/Share;"));
        assertNull(TargetRemap.sugarName("Ljava/lang/Deprecated;"));

        MethodNode handler = new MethodNode(Opcodes.ACC_PRIVATE, "h", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;I)V", null, null);
        @SuppressWarnings("unchecked")
        List<AnnotationNode>[] params = new List[2];
        AnnotationNode local = new AnnotationNode("Ltop/example/libs/com/llamalad7/mixinextras/sugar/Local;");
        params[1] = new ArrayList<>(List.of(local));
        handler.invisibleParameterAnnotations = params;
        assertTrue(TargetRemap.sugarOnly(handler, 0, 2));
        local.values = new ArrayList<>(List.of("argsOnly", true));
        assertFalse(TargetRemap.sugarOnly(handler, 0, 2), "names a parameter of the target");
    }
}
