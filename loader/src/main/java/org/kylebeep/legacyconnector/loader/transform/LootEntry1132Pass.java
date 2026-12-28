package org.kylebeep.legacyconnector.loader.transform;

import java.util.Map;
import org.objectweb.asm.tree.ClassNode;

/**
 * Forward stage Y0: 1.13.2's {@code LootEntry}, which a mod's own loot entry extends, became the entry container of 1.14, with another constructor and
 * other methods to fill in. Such a class gets the layer's {@code LootEntry1132} as its super class, which has the old ones. Every other use of the type
 * stays the container's. Runs after the class renames.
 */
final class LootEntry1132Pass {
    private static final Map<String, String> SUPER = Map.of("net/minecraft/world/level/storage/loot/entries/LootPoolEntryContainer",
            "org/kylebeep/legacyconnector/v1_13_2/migrate/LootEntry1132");

    private LootEntry1132Pass() {}

    static int apply(ClassNode node) {
        return StageInterfaces.reparent(node, SUPER);
    }
}
