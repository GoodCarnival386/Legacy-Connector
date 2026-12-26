package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** A block entity that inherits its {@code Container} methods from an interface keeps them: 1.21.1's base class would otherwise answer for it. */
class ContainerDefaults1201Test {
    private static final String BASE = "net/minecraft/world/level/block/entity/BaseContainerBlockEntity";

    @Test
    void delegatingInterfaceWinsOverTheBaseClass() {
        ClassNode itf = node("m/Delegating", "java/lang/Object", Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT);
        itf.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "isEmpty", "()Z", null, null));
        itf.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "getItem", "(I)Lnet/minecraft/world/item/ItemStack;", null, null));
        ClassNode entity = node("m/Entity", BASE, Opcodes.ACC_PUBLIC);
        entity.interfaces = List.of("m/Delegating");
        entity.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "isEmpty", "()Z", null, null));
        Mc1201Migration.Counts counts = new Mc1201Migration.Counts();
        Mc1201Migration.keepInventoryDefaults(entity, new Mc1201Hierarchy().add(itf).add(entity), counts);
        // getItem is delegated; isEmpty is the class's own and the rest have no default
        assertEquals(1, counts.bridges);
        assertEquals(List.of("isEmpty", "getItem"), entity.methods.stream().map(m -> m.name).toList());
    }

    private static ClassNode node(String name, String parent, int access) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.name = name;
        node.superName = parent;
        node.access = access;
        node.interfaces = List.of();
        return node;
    }
}
