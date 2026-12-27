package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The light a 1.12.2 block takes, asked through its modern block as the game's light engine does. */
class OwnLightOpacity1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    /** A full block one sees through. */
    private static class Glass extends Block {
        Glass() { super(Material.GLASS); }
        @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    }

    /** An opaque cube, but only once its constructor has run. */
    private static class LateCube extends Block {
        private final boolean opaque;
        LateCube() { super(Material.ROCK); opaque = true; }
        @Override public boolean isOpaqueCube(IBlockState state) { return opaque; }
    }

    private static int light(Block legacy, String name) {
        legacy.setRegistryName(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("ownlight", name));
        var modern = new Legacy1122PlainBlock(legacy, legacy instanceof Glass ? BlockBehaviour.Properties.of().noOcclusion() : BlockBehaviour.Properties.of());
        legacy.mcc$modern = modern;
        BlockState state = modern.defaultBlockState();
        return state.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    @Test
    void aFullSeeThroughBlockLetsAllLightThrough() {
        assertEquals(0, light(new Glass(), "glass"), "the game's own rule says 1 for this shape");
    }

    @Test
    void whatTheModSetCounts() {
        assertEquals(3, light(new Glass().setLightOpacity(3), "dim"));
        assertEquals(15, light(new Glass().setLightOpacity(255), "dark"));
    }

    @Test
    void anOpaqueCubeGoesByItsNumberToo() {
        assertEquals(15, light(new Block(Material.ROCK), "stone"), "Block's constructor: 255");
        assertEquals(0, light(new Block(Material.ROCK).setLightOpacity(0), "open"));
        assertEquals(3, light(new Block(Material.ROCK).setLightOpacity(3), "dim_cube"));
        assertEquals(15, light(new Block(Material.ROCK).setLightOpacity(15), "closed"));
    }

    @Test
    void theNumberIsWhatTheConstructorSaw() {
        assertEquals(0, light(new LateCube(), "late"), "no opaque cube while Block's constructor asked");
    }
}
