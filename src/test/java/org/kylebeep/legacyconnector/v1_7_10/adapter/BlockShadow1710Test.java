package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** How much a 1.7.10 block darkens the corners beside it: 0.2 for a normal block of a solid material (isBlockNormalCube), 1 for every other. */
class BlockShadow1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static class Shaped extends Block {
        private final boolean opaque, normal;
        Shaped(Material material, boolean opaque, boolean normal) { super(material); this.opaque = opaque; this.normal = normal; }
        @Override public boolean isOpaqueCube() { return opaque; }
        @Override public boolean renderAsNormalBlock() { return normal; }
    }

    private static float shade(Block legacy) {
        return LegacyBlockAdapter.create(legacy).block().defaultBlockState().getShadeBrightness(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    @Test
    void aMachineThatIsNoOpaqueCubeCastsAShadow() {
        assertEquals(0.2F, shade(new Shaped(Material.iron, false, true)));
    }

    @Test
    void anOpaqueCubeCastsAShadow() {
        assertEquals(0.2F, shade(new Shaped(Material.rock, true, true)));
    }

    @Test
    void aGlassOfAnOpaqueMaterialCastsNone() {
        assertEquals(1.0F, shade(new Shaped(Material.rock, false, false)));
    }

    @Test
    void aMaterialThatDoesNotStopMovementCastsNone() {
        assertEquals(1.0F, shade(new Shaped(Material.water, false, true)));
    }
}
