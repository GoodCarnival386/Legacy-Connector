package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O rows: an @At without an ordinal in a method where 1.21.1 added calls of its target is pinned to the 1.20.1 call. */
class PinnedOrdinal1201Test {
    private static final String COPY_OF = "Lcom/google/common/collect/ImmutableMap;copyOf(Ljava/util/Map;)Lcom/google/common/collect/ImmutableMap;";
    private static final String HOST = "net/minecraft/client/resources/language/ClientLanguage";

    private static AnnotationNode injector(String method) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyArg;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(method))));
        return a;
    }

    private static AnnotationNode at(String target) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        a.values = new ArrayList<>(List.of("value", "INVOKE", "target", target));
        return a;
    }

    private static Object ordinal(AnnotationNode at) {
        for (int i = 0; i + 1 < at.values.size(); i += 2) if ("ordinal".equals(at.values.get(i))) return at.values.get(i + 1);
        return null;
    }

    @Test
    void anUnpinnedCallInALanguageLoadIsPinnedToTheFirstCopy() {
        AnnotationNode at = at(COPY_OF);
        assertTrue(InjectionRepair.pinOrdinal(injector("loadFrom"), at, List.of(HOST)));
        assertEquals(0, ordinal(at));
    }

    @Test
    void aFullSelectorIsMatchedByName() {
        AnnotationNode at = at(COPY_OF);
        assertTrue(InjectionRepair.pinOrdinal(injector("L" + HOST + ";loadFrom(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;Z)Lnet/minecraft/client/resources/language/ClientLanguage;"), at, List.of(HOST)));
        assertEquals(0, ordinal(at));
    }

    @Test
    void anExplicitOrdinalOtherHostsAndOtherTargetsAreLeftAlone() {
        AnnotationNode explicit = at(COPY_OF);
        explicit.values.addAll(List.of("ordinal", 1));
        assertFalse(InjectionRepair.pinOrdinal(injector("loadFrom"), explicit, List.of(HOST)));
        assertEquals(1, ordinal(explicit));
        assertFalse(InjectionRepair.pinOrdinal(injector("loadFrom"), at(COPY_OF), List.of("net/minecraft/locale/Language")));
        assertFalse(InjectionRepair.pinOrdinal(injector("loadFrom"), at("Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"), List.of(HOST)));
        assertFalse(InjectionRepair.pinOrdinal(injector("getOrDefault"), at(COPY_OF), List.of(HOST)));
    }
}
