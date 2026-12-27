package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The 1.19.3 and 1.19.4 stages: their place in the chain, and that they carry stage C's rows. */
class Stage1194Test {
    @Test
    void theChains() {
        assertEquals(List.of(ForwardStage.E_1194, ForwardStage.D_1201), ForwardStage.chainFrom("1.19.4"));
        assertEquals(List.of(ForwardStage.E_1193, ForwardStage.E_1194, ForwardStage.D_1201), ForwardStage.chainFrom("1.19.3"));
        assertEquals(List.of(ForwardStage.C_1192, ForwardStage.D_1201), ForwardStage.chainFrom("1.19.2"));
        assertTrue(ForwardStage.reads1192(ForwardStage.chainFrom("1.19.3")));
    }

    @Test
    void stageCsRowsAreRead() {
        String key = "net/minecraft/core/BlockPos.<init>(DDD)V";
        assertTrue(Mc1201Tables.forSource("1.19.4").calls.containsKey(key));
        assertTrue(Mc1201Tables.forSource("1.19.3").calls.containsKey(key));
    }

    @Test
    void theCreativeTabStandInOfStageCIsLeftOut() throws Exception {
        assertTrue(new String(ForwardStage.C_1192.read("mc-classes.tsv"), "UTF-8").contains("\nnet/minecraft/world/item/CreativeModeTab\t"));
        String later = new String(ForwardStage.E_1194.read("mc-classes.tsv"), "UTF-8");
        assertTrue(!later.contains("\nnet/minecraft/world/item/CreativeModeTab\t") && later.contains("net/minecraft/world/level/material/Material\t"));
    }
}
