package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureBoundingBox;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureComponent;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * What a 1.7.10 village component sees of a modern village: a ring built around the paths (Witchery's town wall widens each by 20 blocks across it
 * and 7 along it) covers every building and stands no further out than around 1.7.10's houses.
 */
class VillageStandIns1710Test {
    private static final int ACROSS = 20;

    @BeforeAll
    static void game() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** The stand-ins of a street along x (z 0 to 2) with one building of this depth behind it or in front of it. */
    @SuppressWarnings("unchecked")
    private static List<StructureComponent> standIns(int depth, boolean behind) throws Exception {
        BoundingBox street = new BoundingBox(0, 64, 0, 30, 66, 2);
        BoundingBox house = behind ? new BoundingBox(5, 64, 3, 13, 70, 2 + depth) : new BoundingBox(5, 64, -depth, 13, 70, -1);
        var element = new LegacyVillagePoolElement("none", "plains", List.of(street), List.of(house), StructureTemplatePool.Projection.RIGID);
        var start = new StructureVillagePieces.Start(null, 0, new Random(0), 0, 0, new ArrayList<>(), 0);
        var m = LegacyVillagePoolElement.class.getDeclaredMethod("standIns", StructureVillagePieces.Start.class, int.class);
        m.setAccessible(true);
        return (List<StructureComponent>) m.invoke(element, start, 0);
    }

    private static void check(int depth, boolean behind, int strips) throws Exception {
        String what = depth + " deep, " + (behind ? "behind" : "in front");
        List<StructureComponent> all = standIns(depth, behind);
        List<StructureComponent> paths = all.stream().filter(c -> c instanceof StructureVillagePieces.Path).toList();
        assertEquals(strips + 1, paths.size(), what + ": strips and the street");
        assertEquals(strips + 2, all.size(), what + ": and the building itself");
        StructureBoundingBox house = all.get(0).getBoundingBox();
        assertEquals(depth, house.maxZ - house.minZ + 1, what + ": the whole building is occupied ground");
        StructureBoundingBox atStreet = paths.get(strips - 1).getBoundingBox();
        assertEquals(behind ? 3 : -1, atStreet.minZ, what + ": the strip at the street comes last");
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (StructureComponent p : paths) {
            low = Math.min(low, p.getBoundingBox().minZ - ACROSS);
            high = Math.max(high, p.getBoundingBox().maxZ + ACROSS);
        }
        assertTrue(low <= house.minZ && high >= house.maxZ, what + ": the ring covers the building");
        assertTrue(low >= -23 && high <= 2 + 23, what + ": the ring stands at most 23 blocks from the street, not " + low + " to " + high);
    }

    @Test
    void theRingStandsAsFarOutAsAroundOldHouses() throws Exception {
        for (boolean behind : new boolean[] {true, false}) {
            check(7, behind, 1);
            check(13, behind, 1);
            check(15, behind, 3);
        }
    }
}
