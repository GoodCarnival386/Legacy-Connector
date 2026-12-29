package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge asks a village piece for a profession; one that only knows the numbered question of vanilla still answers through it. */
class VillageProfession1122Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    public static class House extends StructureVillagePieces.Village {
        @Override
        public boolean addComponentParts(World world, Random random, StructureBoundingBox box) {
            return true;
        }
    }

    /** The second villager of this one is a priest, the others are what they were. */
    public static final class Church extends House {
        @Override
        public int chooseProfession(int count, int profession) {
            return count == 1 ? 2 : profession;
        }
    }

    @Test
    void theNumberedAnswerCounts() {
        var butcher = VillagerRegistry.getById(4);
        assertSame(butcher, new House().chooseForgeProfession(0, butcher));
        assertSame(butcher, new Church().chooseForgeProfession(0, butcher));
        assertSame(VillagerRegistry.getById(2), new Church().chooseForgeProfession(1, butcher));
    }
}
