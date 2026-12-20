package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.MethodNode;

/**
 * A name-only {@code @Inject} into a method the host overloads (the loot stand-in keeps 1.19.2's apply(json, resources, profiler) beside 1.20.1's
 * apply(collected)): the handler's arguments before its CallbackInfo name the overload; Mixin would take the first one.
 */
class InjectOverload1201Test {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String NEW = "(Ljava/util/Map;)V";
    private static final String OLD = "(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V";
    private static final List<String> APPLY = List.of(NEW, OLD);

    private static MethodNode handler(String desc) {
        return new MethodNode(Opcodes.ACC_PRIVATE, "appendTables", desc, null, null);
    }

    @Test
    void theCapturedArgumentsPickTheOverload() {
        assertEquals(OLD, InjectionRepair.overloadOfCallback(handler("(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
                + "Lnet/minecraft/util/profiling/ProfilerFiller;" + CI + ")V"), APPLY));
        assertEquals(NEW, InjectionRepair.overloadOfCallback(handler("(Ljava/util/Map;" + CI + ")V"), APPLY));
        // captured locals after the callback do not count
        assertEquals(NEW, InjectionRepair.overloadOfCallback(handler("(Ljava/util/Map;" + CIR + "Ljava/lang/String;)V"), APPLY));
    }

    @Test
    void aHandlerWithoutArgumentsOrAnAmbiguousOneIsLeftAlone() {
        assertNull(InjectionRepair.overloadOfCallback(handler("(" + CI + ")V"), APPLY));
        assertNull(InjectionRepair.overloadOfCallback(handler("(Ljava/util/Map;" + CI + ")V"), List.of(NEW, "(Ljava/util/Map;)Z")));
        assertNull(InjectionRepair.overloadOfCallback(handler("(Ljava/lang/String;" + CI + ")V"), APPLY));
    }
}
