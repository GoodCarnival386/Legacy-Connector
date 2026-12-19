package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelSimulatedRW;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

/** A 1.16 tree feature's own {@code doPlace} is found for the game's tree feature to run (TreeLegacyPlace1165Mixin). */
class TreeLegacyDoPlace1165Test {
    /** As 1.16 Biomes O' Plenty's base tree class: the 1.16 shape, public. */
    abstract static class LegacyBase extends TreeFeature {
        LegacyBase() {
            super(TreeConfiguration.CODEC);
        }

        public boolean doPlace(LevelSimulatedRW level, Random random, BlockPos pos, Set<BlockPos> logs, Set<BlockPos> leaves, BoundingBox box,
                TreeConfiguration config) {
            return true;
        }
    }

    static final class LegacyTree extends LegacyBase {
    }

    static final class ModernTree extends TreeFeature {
        ModernTree() {
            super(TreeConfiguration.CODEC);
        }
    }

    @Test
    void aSubclassWithThe116ShapeIsFoundOnItsBase() {
        var m = Trees1165.legacyDoPlace(LegacyTree.class);
        assertNotNull(m);
        assertEquals(LegacyBase.class, m.getDeclaringClass());
    }

    @Test
    void theGamesTreesHaveNone() {
        assertNull(Trees1165.legacyDoPlace(TreeFeature.class));
        assertNull(Trees1165.legacyDoPlace(ModernTree.class));
    }
}
