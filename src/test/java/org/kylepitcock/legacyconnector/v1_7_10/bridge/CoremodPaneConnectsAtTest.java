package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Forge's {@code BlockPane.canPaneConnectTo} as a library coremod rewrote it in 1.7.10 (read off the transformed class): its whole rule, from the
 * {@code getOpposite} call on, replaced by a static hook taking the world, the neighbour's position and the side. The hook list line lands on
 * {@code PANE_CONNECTS_AT} and not on the block-only pane place.
 */
class CoremodPaneConnectsAtTest {
    private static final String KEY = "net/minecraft/block/BlockPane.canPaneConnectTo(Lnet/minecraft/world/IBlockAccess;IIILnet/minecraftforge/common/util/ForgeDirection;)Z"
            + "#replace:getOpposite()Lnet/minecraftforge/common/util/ForgeDirection;";

    @Test
    void theHookLandsOnThePlace() throws Exception {
        CoremodHookIndex index = new CoremodHookIndex();
        index.add(KEY + "\tmod/Hooks\tpaneConnectsTo\t(Lnet/minecraft/world/IBlockAccess;IIILnet/minecraftforge/common/util/ForgeDirection;)Z");
        Set<CoremodSites.Listed> earlier = Collections.newSetFromMap(new IdentityHashMap<>());
        assertTrue(index.take(new String[] {"net/minecraft/block/BlockPane.func_150098_a(Lnet/minecraft/block/Block;)Z#const:1"}, earlier).isEmpty());
        List<String> taken = new ArrayList<>();
        for (CoremodSites.Listed l : index.take(new String[] {KEY}, earlier)) taken.add(l.name());
        assertEquals(List.of("paneConnectsTo"), taken);
    }

    @Test
    void thePlaceIsKeyedByTheSameMethod() throws Exception {
        var source = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/java/org/kylepitcock/legacyconnector/v1_7_10/bridge/CoremodSitesMobs.java"));
        String joined = source.replaceAll("\"\\s*\\+\\s*\"", "");
        assertTrue(joined.contains(KEY), "PANE_CONNECTS_AT is keyed by " + KEY);
    }
}
