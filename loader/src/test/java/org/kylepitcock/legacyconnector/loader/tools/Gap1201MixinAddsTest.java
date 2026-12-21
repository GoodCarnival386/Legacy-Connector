package org.kylepitcock.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The gap survey merges what mixins add into their targets, as the game does when it applies them: a call to a method a mixin adds to a Minecraft class
 * (KubeJS's {@code kjs$} methods on Block) links at run time and is no gap. Shadowed members are not added: they must exist in the target already.
 */
class Gap1201MixinAddsTest {

    private static ClassNode mixin(String name, Object... mixinValues) {
        ClassNode n = new ClassNode();
        n.name = name;
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>(List.of("dev/example/BlockKJS"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of(mixinValues));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null));
        n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "kjs$getId", "()Ljava/lang/String;", null, null));
        MethodNode shadow = new MethodNode(Opcodes.ACC_PUBLIC, "getDescriptionId", "()Ljava/lang/String;", null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        n.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, "kjs$builder", "Ljava/lang/Object;", null, null));
        return n;
    }

    @Test
    void aMixinAddsItsOwnMethodsFieldsAndInterfacesButNotItsShadows() {
        ClassNode n = mixin("dev/example/mixin/BlockMixin", "value", List.of(Type.getObjectType("net/minecraft/world/level/block/Block")));
        Gap1201.recordMixin(n);
        Gap1201.MixinAdds adds = Gap1201.MIXIN_ADDS.get("dev/example/mixin/BlockMixin");
        assertEquals(List.of("net/minecraft/world/level/block/Block"), adds.targets());
        assertTrue(adds.methods().contains("kjs$getId()Ljava/lang/String;"));
        assertFalse(adds.methods().contains("getDescriptionId()Ljava/lang/String;"), "a shadow must already exist in the target");
        assertFalse(adds.methods().stream().anyMatch(m -> m.startsWith("<init>")));
        assertEquals(List.of("kjs$builder:Ljava/lang/Object;"), adds.fields());
        assertEquals(List.of("dev/example/BlockKJS"), adds.interfaces());
    }

    @Test
    void stringTargetsAreReadToo() {
        ClassNode n = mixin("dev/example/mixin/Hidden", "targets", List.of("net.minecraft.world.level.block.Block$1"));
        assertEquals(List.of("net/minecraft/world/level/block/Block$1"), Gap1201.mixinTargets(n));
    }

    @Test
    void aClassThatIsNoMixinAddsNothing() {
        ClassNode n = new ClassNode();
        n.name = "dev/example/Plain";
        n.interfaces = new ArrayList<>();
        Gap1201.recordMixin(n);
        assertFalse(Gap1201.MIXIN_ADDS.containsKey("dev/example/Plain"));
    }

    /**
     * A mixin into data generators only (an accessor of vanilla's RecipeProvider, a mixin into the model builders under their NeoForge name) applies only in
     * data generation: its references are not counted as the game's. One run-time target among them (or a run-time target alone) keeps it counted.
     */
    @Test
    void aMixinIntoDataGeneratorsOnlyIsDataGeneration() {
        java.util.function.Predicate<String> generator = t -> Gap1201.dataProvider(t, c -> null);
        ClassNode accessor = mixin("dev/example/mixin/RecipeProviderAccessor", "value", List.of(Type.getObjectType("net/minecraft/data/recipes/RecipeProvider")));
        assertTrue(Gap1201.datagenMixin(accessor, generator));
        ClassNode models = mixin("dev/example/mixin/ModelBuilderMixin", "value", List.of(Type.getObjectType("net/neoforged/neoforge/client/model/generators/ModelBuilder")));
        assertTrue(Gap1201.datagenMixin(models, generator));
        ClassNode block = mixin("dev/example/mixin/BlockMixin", "value", List.of(Type.getObjectType("net/minecraft/world/level/block/Block")));
        assertFalse(Gap1201.datagenMixin(block, generator), "a run-time target");
        ClassNode both = mixin("dev/example/mixin/Both", "value", List.of(Type.getObjectType("net/minecraft/data/recipes/RecipeProvider"),
                Type.getObjectType("net/minecraft/world/item/crafting/RecipeManager")));
        assertFalse(Gap1201.datagenMixin(both, generator), "one run-time target among them");
        ClassNode bootstrap = mixin("dev/example/mixin/Placements", "value", List.of(Type.getObjectType("net/minecraft/data/worldgen/placement/VegetationPlacements")));
        assertFalse(Gap1201.datagenMixin(bootstrap, generator), "worldgen bootstrap runs in the game");
        ClassNode plain = new ClassNode();
        plain.name = "dev/example/Plain";
        assertFalse(Gap1201.datagenMixin(plain, generator), "no mixin");
    }
}
