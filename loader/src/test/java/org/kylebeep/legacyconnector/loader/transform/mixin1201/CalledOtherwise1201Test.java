package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;

class CalledOtherwise1201Test {
    private static final String OLD = "Lnet/minecraft/server/level/ServerPlayer;initMenu()V";
    private static final String NOW = "Lnet/minecraft/server/level/ServerPlayer;initInventoryMenu()V";

    private static AnnotationNode at() {
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new java.util.ArrayList<>(List.of("value", "INVOKE", "target", OLD));
        return at;
    }

    @Test
    void aJoinHookStandsBesideTheCallOfToday() {
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        AnnotationNode at = at();
        assertTrue(InjectionRepair.calledOtherwise(inject, at, List.of("net/minecraft/server/players/PlayerList")));
        assertEquals(NOW, at.values.get(3));
    }

    @Test
    void otherCallersAndOtherInjectorsKeepTheirCall() {
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        assertFalse(InjectionRepair.calledOtherwise(inject, at(), List.of("net/minecraft/server/level/ServerPlayer")));
        AnnotationNode redirect = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Redirect;");
        assertFalse(InjectionRepair.calledOtherwise(redirect, at(), List.of("net/minecraft/server/players/PlayerList")));
    }
}
