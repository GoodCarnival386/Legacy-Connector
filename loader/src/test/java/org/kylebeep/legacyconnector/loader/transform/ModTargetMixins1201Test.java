package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** A mixin of a mod's class follows the method the migration renamed there; hooks of the old recipe reader move to the layer's. */
class ModTargetMixins1201Test {
    private static final String POSE = "(Lnet/minecraft/world/entity/Pose;)Lnet/minecraft/world/entity/EntityDimensions;";

    private static ClassNode type(String name, String superName) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        return n;
    }

    private static ClassNode mixin(String target) {
        ClassNode n = type("test/AMixin", "java/lang/Object");
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static AnnotationNode annotation(MethodNode m, String desc, Object... values) {
        AnnotationNode a = new AnnotationNode(desc);
        a.values = new ArrayList<>(List.of(values));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        return a;
    }

    @Test
    void aMixinOfAModsClassFollowsItsRenamedOverride() {
        ClassNode swet = type("test/Swet", "net/minecraft/world/entity/LivingEntity");
        swet.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "getDimensions", POSE, null, null));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(swet);
        ClassNode mixin = mixin("test/Swet");
        MethodNode shadow = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getDimensions", POSE, null, null);
        annotation(shadow, "Lorg/spongepowered/asm/mixin/Shadow;");
        MethodNode hook = new MethodNode(Opcodes.ACC_PRIVATE, "hook", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V", null, null);
        AnnotationNode inject = annotation(hook, "Lorg/spongepowered/asm/mixin/injection/Inject;", "method", new ArrayList<>(List.of("getDimensions")));
        mixin.methods.add(shadow);
        mixin.methods.add(hook);
        Mixin1201.apply(mixin, Map.of(), h, Mc1201Tables.get(), new Mixin1201.Stats());
        assertEquals("getDefaultDimensions", shadow.name);
        assertEquals(List.of("getDefaultDimensions"), inject.values.get(1));
    }

    @Test
    void aHookOfTheOldRecipeReaderMovesToTheLayers() {
        ClassNode mixin = mixin("net/minecraft/world/item/crafting/RecipeManager");
        String recipe = "Lnet/minecraft/world/item/crafting/Recipe;";
        MethodNode hook = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "chest", "(" + recipe + ")" + recipe, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "RETURN"));
        annotation(hook, "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;", "method", new ArrayList<>(List.of("fromJson")), "at", new ArrayList<>(List.of(at)));
        mixin.methods.add(hook);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(mixin, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(List.of(), st.dropped);
        assertEquals(List.of("org/kylebeep/legacyconnector/v1_20_1/migrate/RecipeJson1201"), Mixin1201.targetsOf(mixin));
    }
}
