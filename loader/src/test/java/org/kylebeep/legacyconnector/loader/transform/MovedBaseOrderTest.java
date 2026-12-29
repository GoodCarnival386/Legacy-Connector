package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A class whose superclass became an interface extends the layer's class instead (StageInterfaces), and so does every class below it. The classes of a jar
 * are translated one after the other: a class that came before its own base was not known to extend the layer's class, and its override got no bridge
 * (a 1.14.4 renderer below a mod's own abstract TileEntityRenderer: AbstractMethodError, nothing drawn).
 */
class MovedBaseOrderTest implements Opcodes {
    private static final String RENDERER = "net/minecraft/client/renderer/blockentity/BlockEntityRenderer";
    private static final String OLD = "(Lnet/minecraft/world/level/block/entity/BlockEntity;DDDFI)V";
    private static final String NOW = "(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V";

    private static ClassNode cls(String name, String parent, int access) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC | access;
        n.name = name;
        n.superName = parent;
        return n;
    }

    private static ClassNode drawing(String name, String parent) {
        ClassNode n = cls(name, parent, 0);
        MethodNode m = new MethodNode(ACC_PUBLIC, "render", OLD, null, null);
        m.visitInsn(RETURN);
        m.maxLocals = 10;
        n.methods.add(m);
        return n;
    }

    /** As Forge1201Transformer's loop: each class gets its new superclass and then its bridges, before the next one is looked at. */
    private static void translate(Map<String, ClassInfo> peers, ClassNode... classes) {
        Mc1201Hierarchy h = new Mc1201Hierarchy().peers(peers).source("1.14.4");
        for (ClassNode c : classes) h.add(c);
        Mc1201Tables t = Mc1201Tables.loadChain(ForwardStage.chainFrom("1.14.4"));
        for (ClassNode c : classes) {
            StageInterfaces.apply(c, "1.14.4");
            Mc1201Migration.apply(c, h, t);
        }
    }

    private static long bridges(ClassNode c) {
        return c.methods.stream().filter(m -> m.name.equals("render") && m.desc.equals(NOW)).count();
    }

    @Test
    void aClassIsBridgedWhicheverOfItAndItsBaseComesFirst() {
        for (boolean baseFirst : new boolean[] {true, false}) {
            ClassNode base = cls("test/Base", RENDERER, ACC_ABSTRACT), totem = drawing("test/Totem", "test/Base");
            translate(Map.of(), baseFirst ? new ClassNode[] {base, totem} : new ClassNode[] {totem, base});
            assertEquals(1, bridges(totem), "base first: " + baseFirst);
        }
    }

    @Test
    void aBaseInAnotherJarIsKnownByItsNewSuperclass() {
        ClassInfo base = new ClassInfo("lib/Base", RENDERER, List.of(), ACC_PUBLIC | ACC_ABSTRACT);
        ClassNode totem = drawing("test/Totem", "lib/Base");
        translate(Map.of(base.name, StageInterfaces.moved(base, "1.14.4")), totem);
        assertEquals(1, bridges(totem));
    }

    /** The layer's class stands in for the interface, so what holds for the interface still holds for the class. */
    @Test
    void theClassStillIsWhatItWas() {
        ClassNode base = cls("test/Base", RENDERER, ACC_ABSTRACT);
        Mc1201Hierarchy h = new Mc1201Hierarchy().source("1.14.4").add(base);
        assertTrue(h.isSubclassOf("test/Base", RENDERER));
        assertTrue(h.isSubclassOf("test/Base", StageInterfaces.successors("1.14.4").get(RENDERER)));
    }

    /** An interface that became a class: the layer's class a mod's class gets for it is above the classes below that one, too. */
    @Test
    void anImplementedInterfaceThatIsAClassNowIsAboveTheClass() {
        for (var e : StageInterfaces.adaptersOf("1.18.2").entrySet()) {
            ClassNode base = cls("test/Own", "java/lang/Object", 0), below = cls("test/Below", "test/Own", 0);
            base.interfaces.add(e.getKey());
            Mc1201Hierarchy h = new Mc1201Hierarchy().source("1.18.2").add(base).add(below);
            assertTrue(h.isSubclassOf("test/Below", e.getValue()), e.getKey());
        }
    }
}
