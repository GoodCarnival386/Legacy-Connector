package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Every block of 1.7.10 that is several blocks today holds a mod's replacement in each of them. */
class SplitVanillaBlocks1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void everySplitBlock() {
        var wrong = new ArrayList<String>();
        int split = 0;
        java.util.Objects.requireNonNull(legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone); // the game's blocks are made when a mod first asks for one
        for (Block slot : BlockBridge.vanillaSlots()) {
            var moderns = BlockBridge.vanillaModerns(slot);
            moderns.remove(net.minecraft.world.level.block.Blocks.AIR);
            if (moderns.size() < 2) continue;
            split++;
            String name = slot.mcc$vanilla.legacyName();
            String why = VanillaSwap1710.misfit(slot, moderns);
            System.out.println("SPLIT\t" + name + "\t" + (why == null ? "runs" : why) + "\t"
                    + moderns.stream().map(b -> BuiltInRegistries.BLOCK.getKey(b).getPath()).sorted().collect(Collectors.joining(" ")));
            if (why != null) wrong.add(name + ": " + why);
            for (var modern : moderns) {
                if (modern.getStateDefinition().getPossibleStates().stream().noneMatch(s -> BlockBridge.rawLegacyBlock(s) == slot)) {
                    wrong.add(name + " is read in no state of " + modern);
                }
            }
        }
        System.out.println("SPLIT\t" + split + " blocks");
        assertTrue(split > 20, "only " + split);
        assertEquals(List.of(), wrong);
    }
}
