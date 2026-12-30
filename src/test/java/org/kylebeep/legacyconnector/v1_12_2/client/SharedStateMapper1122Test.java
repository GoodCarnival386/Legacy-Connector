package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.statemap.StateMapperBase;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod that gives all its ore blocks one state mapper: each block has its own models, not those of the block asked last. */
class SharedStateMapper1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aSharedMapperAnswersForTheBlockThatIsAsked() {
        Block iron = new Block(Material.ROCK), gold = new Block(Material.ROCK);
        var mapper = new StateMapperBase() {
            @Override
            public ModelResourceLocation getModelResourceLocation(IBlockState state) {
                return new ModelResourceLocation("testmod:block/ore_" + (state.getBlock() == iron ? "iron" : "gold"), "dacite");
            }
        };
        Map<IBlockState, ModelResourceLocation> first = ModelLoader.mcc$ownStateModels(mapper, iron);
        Map<IBlockState, ModelResourceLocation> second = ModelLoader.mcc$ownStateModels(mapper, gold);
        assertEquals(2, mapper.putStateModelLocations(gold).size(), "the mapper itself keeps every block it was asked about, as in 1.12");
        assertEquals(Set.of("testmod:block/ore_iron#dacite"), names(first));
        assertEquals(Set.of("testmod:block/ore_gold#dacite"), names(second));
        assertEquals(Set.of("testmod:block/ore_iron#dacite"), names(ModelLoader.mcc$ownStateModels(mapper, iron)), "asked again after the other");
    }

    private static Set<String> names(Map<IBlockState, ModelResourceLocation> models) {
        return models.values().stream().map(Object::toString).collect(java.util.stream.Collectors.toSet());
    }

    private static SimpleBakedModel cube(int quads) {
        Map<Direction, List<net.minecraft.client.renderer.block.model.BakedQuad>> sides = new java.util.EnumMap<>(Direction.class);
        for (Direction d : Direction.values()) sides.put(d, List.of());
        var quad = new net.minecraft.client.renderer.block.model.BakedQuad(new int[32], -1, Direction.UP, null, true);
        return new SimpleBakedModel(java.util.Collections.nCopies(quads, quad), sides, true, true, true, null, ItemTransforms.NO_TRANSFORMS, ItemOverrides.EMPTY);
    }

    @Test
    void aModelOfTheGameIsMadeTheBlocksOnce() {
        BakedModel model = cube(2);
        BakedModel ofBlock = Models1122.ofBlock(model, Map.of());
        assertNotSame(model, ofBlock);
        assertSame(ofBlock, Models1122.ofBlock(ofBlock, Map.of()));
        assertNull(Models1122.ofBlock(null, Map.of()));
    }

    @Test
    void theMissingModelStaysRecognisable() {
        BakedModel missing = cube(1), copy = cube(1), model = cube(2);
        var models = Map.of(net.minecraft.client.resources.model.ModelBakery.MISSING_MODEL_VARIANT, missing);
        assertSame(missing, Models1122.ofBlock(missing, models));
        assertSame(copy, Models1122.ofBlock(copy, models), "a copy baked for a location whose file failed to load");
        assertTrue(Models1122.looksMissing(Models1122.ofBlock(copy, models), missing));
        assertNotSame(model, Models1122.ofBlock(model, models));
    }
}
