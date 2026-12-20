package org.kylepitcock.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Put-backs that differ from 1.21.1 take the 1.20.1 path only when a translated mixin hooks them: without one (a pack with no such mod) the answer
 * is no and 1.21.1's behaviour stays; with one, by exact selector, bare name, owner-qualified selector or overwrite, it is yes.
 */
class LegacyHookTargetsTest {
    private static final String FIVE = "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;I)Ljava/util/List;";

    private static ClassNode mixin(String annotation, String handlerName, String handlerDesc, String... selectors) {
        ClassNode n = new ClassNode();
        n.name = "mod/mixin/SomeMixin";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, handlerName, handlerDesc, null, null);
        AnnotationNode a = new AnnotationNode(annotation);
        if (selectors.length > 0) a.values = new ArrayList<>(List.of("method", List.of(selectors)));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return n;
    }

    @Test
    void noTranslatedMixinKeepsTheModernPath() {
        assertFalse(LegacyHookTargets.hooked("test/NoHooks", "onSheared", FIVE));
        // a mixin on another method of the class does not count
        LegacyHookTargets.record("test/Other", mixin("Lorg/spongepowered/asm/mixin/injection/Inject;", "h", "()V", "tick()V"));
        assertFalse(LegacyHookTargets.hooked("test/Other", "onSheared", FIVE));
    }

    @Test
    void exactBareQualifiedAndOverwriteSelectorsCount() {
        LegacyHookTargets.record("test/Exact", mixin("Lorg/spongepowered/asm/mixin/injection/Inject;", "h", "()V", "onSheared" + FIVE));
        assertTrue(LegacyHookTargets.hooked("test/Exact", "onSheared", FIVE));
        LegacyHookTargets.record("test/Bare", mixin("Lorg/spongepowered/asm/mixin/injection/ModifyConstant;", "h", "(I)I", "onSheared"));
        assertTrue(LegacyHookTargets.hooked("test/Bare", "onSheared", FIVE));
        LegacyHookTargets.record("test/Qualified", mixin("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", "h", "()V",
                "Ltest/Qualified;onSheared" + FIVE));
        assertTrue(LegacyHookTargets.hooked("test/Qualified", "onSheared", FIVE));
        LegacyHookTargets.record("test/Overwrite", mixin("Lorg/spongepowered/asm/mixin/Overwrite;", "onSheared", FIVE));
        assertTrue(LegacyHookTargets.hooked("test/Overwrite", "onSheared", FIVE));
        assertFalse(LegacyHookTargets.hooked("test/Exact", "onSheared", "()V"));
    }

    @Test
    void onlyThePutBackClassesAreRead() {
        assertTrue(LegacyHookTargets.watched("net/minecraft/world/entity/animal/Sheep"));
        assertFalse(LegacyHookTargets.watched("net/minecraft/world/entity/animal/Cow"));
    }
}
