package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;

/** {@code slot} rows: a @ModifyVariable by index follows its variable into the slot 1.21.1 holds it in. */
class MovedSlot1201Test {
    private static final String LIGHT = "net/minecraft/client/renderer/LightTexture";
    private static final String TEMPLATE = "net/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate";

    /** The index the annotation names after the repair, run the way a mixin's handlers are. */
    private static Object indexAfter(String owner, String method, String handlerDesc, int index, String source) {
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "STORE"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyVariable;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(method)), "at", at, "index", index));
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        counts.source = source;
        InjectionRepair.scopedRetarget(new MethodNode(1, "handler", handlerDesc, null, null), List.of(a), List.of(owner), "test", counts);
        return a.values.get(a.values.indexOf("index") + 1);
    }

    @Test
    void theGammaOfTheLightMapIsFollowedFromTheOldSlot() {
        assertEquals(20, indexAfter(LIGHT, "updateLightTexture(F)V", "(F)F", 16, "1.18.2"));
        assertEquals(20, indexAfter(LIGHT, "updateLightTexture", "(F)F", 16, "1.16.5"));
    }

    @Test
    void aJarWhoseSlotIsTheSameTodayKeepsIt() {
        assertEquals(20, indexAfter(LIGHT, "updateLightTexture(F)V", "(F)F", 20, "1.20.1"));
        assertEquals(16, indexAfter(LIGHT, "updateLightTexture(F)V", "(F)F", 16, "1.20.1"));
    }

    @Test
    void anotherVariableOrMethodIsLeftAlone() {
        assertEquals(15, indexAfter(LIGHT, "updateLightTexture(F)V", "(F)F", 15, "1.18.2"));
        assertEquals(16, indexAfter(LIGHT, "updateLightTexture(F)V", "(I)I", 16, "1.18.2"));
        assertEquals(16, indexAfter(LIGHT, "tick()V", "(F)F", 16, "1.18.2"));
    }

    @Test
    void theStateAStructurePlacesIsOneSlotFurtherThanIn1165() {
        String state = "Lnet/minecraft/world/level/block/state/BlockState;";
        assertEquals(22, indexAfter(TEMPLATE, "placeInWorld", "(" + state + ")" + state, 21, "1.16.5"));
        assertEquals(22, indexAfter(TEMPLATE, "placeInWorld", "(" + state + ")" + state, 22, "1.18.2"));
    }
}
