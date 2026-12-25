package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class LayerHandlers1201Test implements Opcodes {
    private static final String VANILLA = "net/minecraft/world/item/enchantment/Enchantment";
    private static final String LAYER = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyEnchantment";
    private static final String OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";

    private static ClassNode mixin(String desc) {
        ClassNode node = new ClassNode();
        node.name = "test/mixin/AnvilMixin";
        node.methods = new ArrayList<>();
        MethodNode m = new MethodNode(ACC_PRIVATE, "maxLevel", desc, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "L" + VANILLA + ";getMaxLevel()I"));
        AnnotationNode wrap = new AnnotationNode("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;");
        wrap.values = new ArrayList<>(List.of("at", new ArrayList<>(List.of(at))));
        m.visibleAnnotations = new ArrayList<>(List.of(wrap));
        node.methods.add(m);
        return node;
    }

    @Test
    void theHandlerTakesTheGamesTypeAndTheModsBodyKeepsItsOwn() {
        ClassNode node = mixin("(L" + LAYER + ";" + OPERATION + ")I");
        assertEquals(1, LayerHandlers1201.apply(node));
        MethodNode kept = node.methods.get(0), bridge = node.methods.get(1);
        assertEquals("maxLevel$legacyconnector$layer", kept.name);
        assertNull(kept.visibleAnnotations);
        assertEquals("maxLevel", bridge.name);
        assertEquals("(L" + VANILLA + ";" + OPERATION + ")I", bridge.desc);
        assertEquals(1, bridge.visibleAnnotations.size());
    }

    @Test
    void aHandlerWithTheGamesTypeStaysAsItIs() {
        assertEquals(0, LayerHandlers1201.apply(mixin("(L" + VANILLA + ";" + OPERATION + ")I")));
    }
}
