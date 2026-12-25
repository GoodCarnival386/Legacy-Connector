package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The layers a mod's subclass inherits: a door's window is seen through (#233: IC2 Classic's reinforced door was opaque). */
class RenderLayers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void doorsAreCutOut() {
        assertSame(BlockRenderLayer.CUTOUT, new BlockDoor(Material.IRON) {
        }.getRenderLayer());
    }

    @Test
    void stairsAreDrawnAsTheirBlock() {
        var glass = new BlockGlass(Material.GLASS, false);
        assertSame(glass.getRenderLayer(), new BlockStairs(glass.getDefaultState()) {
        }.getRenderLayer());
        var stone = new Block(Material.ROCK);
        assertSame(BlockRenderLayer.SOLID, new BlockStairs(stone.getDefaultState()) {
        }.getRenderLayer());
    }
}
