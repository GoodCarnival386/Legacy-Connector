package org.kylebeep.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderFlat;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderGenerate;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderHell;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod dimension on one of the old game's generators knows its structures again after a restart. */
class OldGenerators1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static class Hills extends ChunkProviderGenerate {
        Hills(World world) {
            super(world, 1L, true);
        }
    }

    @Test
    void theOldGeneratorsLayTheirStructuresOutAgain() {
        assertTrue(LegacyChunkGenerator.rebuildsStructures(ChunkProviderGenerate.class));
        assertTrue(LegacyChunkGenerator.rebuildsStructures(Hills.class));
        assertTrue(LegacyChunkGenerator.rebuildsStructures(ChunkProviderHell.class));
        assertTrue(LegacyChunkGenerator.rebuildsStructures(ChunkProviderFlat.class));
    }

    private static List<String> structures(ChunkProviderFlat flat) {
        List<String> out = new ArrayList<>();
        for (Object o : flat.structureGenerators) out.add(o.getClass().getSimpleName());
        return out;
    }

    /** The superflat generator has the layers of its preset and the structures it names, in the old order; none in a world without them. */
    @Test
    void theSuperflatGeneratorHasWhatItsPresetNames() {
        String preset = "2;7,3x0,2x3,2;1;stronghold,mineshaft,biome_1,village,lake,decoration";
        var flat = new ChunkProviderFlat(null, 1L, true, preset);
        assertEquals(List.of("MapGenVillage", "MapGenScatteredFeature", "MapGenMineshaft", "MapGenStronghold"), structures(flat));
        assertSame(Blocks.bedrock, flat.cachedBlockIDs[0]);
        assertSame(Blocks.air, flat.cachedBlockIDs[2]);
        assertSame(Blocks.dirt, flat.cachedBlockIDs[5]);
        assertSame(Blocks.grass, flat.cachedBlockIDs[6]);
        assertNull(flat.cachedBlockIDs[7]);
        assertTrue(flat.hasDecoration);
        assertNotNull(flat.waterLakeGenerator);
        assertNull(flat.lavaLakeGenerator);
        assertEquals(List.of(), structures(new ChunkProviderFlat(null, 1L, false, preset)));
        assertEquals(List.of("MapGenVillage"), structures(new ChunkProviderFlat(null, 1L, true, null)));
    }
}
