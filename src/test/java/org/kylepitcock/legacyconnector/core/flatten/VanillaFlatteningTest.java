package org.kylepitcock.legacyconnector.core.flatten;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VanillaFlatteningTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void nearestStatePreservesLegacyMetadataForPropertiesAddedAfterFlattening() {
        var dry = Blocks.OAK_STAIRS.defaultBlockState();
        var waterlogged = dry.setValue(BlockStateProperties.WATERLOGGED, true);
        int expected = VanillaFlattening.legacyKey(dry);

        assertTrue(expected >= 0);
        assertEquals(expected, VanillaFlattening.nearestLegacyKey(waterlogged));
    }

    @Test
    void nearestStateReturnsNoMatchForBlocksAddedAfterFlattening() {
        assertEquals(-1, VanillaFlattening.nearestLegacyKey(Blocks.COPPER_BLOCK.defaultBlockState()));
    }

    @Test
    void damageValuesWithoutAFlattenedItemOfTheirOwnShareTheItemOfDamageZero() {
        assertEquals(3, VanillaFlattening.canonicalDamage("minecraft:wool", 3)); // light_blue_wool
        assertEquals(4, VanillaFlattening.canonicalDamage("minecraft:dye", 4)); // lapis_lazuli
        assertEquals(0, VanillaFlattening.canonicalDamage("minecraft:wool", 30000)); // no such wool: white_wool, as the fixer answers
        assertEquals(0, VanillaFlattening.canonicalDamage("minecraft:diamond_sword", 100)); // wear, not a variant
        assertEquals(0, VanillaFlattening.canonicalDamage("minecraft:apple", 7));
        assertEquals(0, VanillaFlattening.canonicalDamage("minecraft:wool", 0));
    }
}
