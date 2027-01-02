package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** An interface a pass adds before the defaults (a 1.15.2 mob's own {@code registerAttributes}) is the layer's own, not an unknown type of the class. */
class PassMarkerDefaultsTest {
    private static final String MERCHANT = "net/minecraft/world/item/trading/Merchant";

    private static boolean getsIsClientSide(String version, String marker) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_8;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "test/Trader";
        n.superName = "net/minecraft/world/entity/animal/Animal";
        n.interfaces = new ArrayList<>(List.of(MERCHANT, marker));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(version));
        return n.methods.stream().anyMatch(m -> m.name.equals("isClientSide") && m.desc.equals("()Z") && (m.access & Opcodes.ACC_ABSTRACT) == 0);
    }

    @Test
    void theInterfaceDefaultsAreStillAdded() {
        assertTrue(getsIsClientSide("1.15.2", Attributes1152Pass.OWN));
        for (String marker : List.of(ClassShape1201.LEGACY_BLOCK_SOURCE, CrossVersionCalls.HYBRID, ModelData1182Pass.LEGACY)) {
            assertTrue(getsIsClientSide("1.16.5", marker), marker);
        }
    }
}
