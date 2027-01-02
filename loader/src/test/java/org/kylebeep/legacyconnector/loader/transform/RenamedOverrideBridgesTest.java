package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A mod's override of a method a later version renamed answers under the new name too, the one the game calls. */
class RenamedOverrideBridgesTest implements Opcodes {
    private static final String TEMPLATES = "()Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;";

    private static void bridged(String version, String sup, String old, String name, String desc) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/Mine";
        c.superName = sup;
        MethodNode m = new MethodNode(ACC_PUBLIC, old, desc, null, null);
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ARETURN));
        c.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h, Mc1201Tables.loadChain(ForwardStage.chainFrom(version)));
        assertTrue(c.methods.stream().anyMatch(x -> x.name.equals(name) && x.desc.equals(desc)), version + " " + name);
    }

    @Test
    void theNewNameIsThere() {
        bridged("1.14.4", "net/minecraft/world/level/GameRules$Value", "func_82756_a", "serialize", "()Ljava/lang/String;");
        bridged("1.13.2", "net/minecraft/world/level/GameRules$Value", "func_82756_a", "serialize", "()Ljava/lang/String;");
        for (String version : new String[] {"1.14.4", "1.17.1", "1.18.1"}) bridged(version, "net/minecraft/server/level/ServerLevel", "structureManager", "getStructureManager", TEMPLATES);
    }
}
