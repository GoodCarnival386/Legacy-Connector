package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;
import testmod1122.Asked1122;

/** A block drawn with a plain model is asked for its layers and states each time a chunk is drawn, as 1.12.2's RenderChunk did. */
class AskedPerMesh1122Test {
    private static final BlockPos AT = new BlockPos(3, 70, -5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private record Plain(ChunkRenderTypeSet types) implements BakedModel {
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand) { return List.of(); }
        @Override public boolean useAmbientOcclusion() { return true; }
        @Override public boolean isGui3d() { return true; }
        @Override public boolean usesBlockLight() { return true; }
        @Override public boolean isCustomRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleIcon() { return null; }
        @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) { return types; }
    }

    @Test
    void theLayerIsAskedForEachTime() throws Exception {
        var layered = new Asked1122.Layered();
        var block = new Legacy1122PlainBlock(layered, BlockBehaviour.Properties.of());
        layered.mcc$modern = block;
        var state = block.defaultBlockState();
        var rand = RandomSource.create(0);
        var plain = new Plain(ChunkRenderTypeSet.of(RenderType.solid()));
        var model = AskedPerMesh1122.of(plain, layered, state, true, true, true);
        assertEquals(List.of(RenderType.solid()), model.getRenderTypes(state, rand, ModelData.EMPTY).asList());
        layered.layer = BlockRenderLayer.TRANSLUCENT;
        assertEquals(List.of(RenderType.translucent()), model.getRenderTypes(state, rand, ModelData.EMPTY).asList());
        layered.layer = null;
        assertTrue(model.getRenderTypes(state, rand, ModelData.EMPTY).isEmpty(), "in no layer: not drawn");
        layered.layer = BlockRenderLayer.SOLID;
        layered.asked.clear();
        model.getModelData(BlocksLevel.of(Map.of(AT, state)), AT, state, ModelData.EMPTY);
        assertEquals(List.of("actual", "extended"), layered.asked);
        assertSame(model, AskedPerMesh1122.of(model, layered, state, true, true, true), "not twice");
        assertSame(plain, AskedPerMesh1122.of(plain, layered, state, false, false, false));
    }

    @Test
    void aModelOfSeveralLayersKeepsThem() {
        var layered = new Asked1122.Layered();
        var block = new Legacy1122PlainBlock(layered, BlockBehaviour.Properties.of());
        layered.mcc$modern = block;
        var both = ChunkRenderTypeSet.of(RenderType.solid(), RenderType.cutout());
        var model = AskedPerMesh1122.of(new Plain(both), layered, block.defaultBlockState(), true, false, false);
        layered.layer = BlockRenderLayer.TRANSLUCENT;
        assertEquals(both.asList(), model.getRenderTypes(block.defaultBlockState(), RandomSource.create(0), ModelData.EMPTY).asList());
    }

    @Test
    void onlyBlocksWhoseAnswerCanChangeAreAsked() {
        assertTrue(AskedPerMesh1122.layers(new Asked1122.Layered()));
        assertTrue(AskedPerMesh1122.layers(new Asked1122.Changing()));
        assertFalse(AskedPerMesh1122.layers(new Asked1122.Leafy()), "one layer, always");
        assertFalse(AskedPerMesh1122.layers(new Asked1122.Plain()));
        assertFalse(AskedPerMesh1122.actual(new Asked1122.Plain()));
        assertTrue(AskedPerMesh1122.actual(new Asked1122.Layered()) && AskedPerMesh1122.extended(new Asked1122.Layered()));
    }
}
