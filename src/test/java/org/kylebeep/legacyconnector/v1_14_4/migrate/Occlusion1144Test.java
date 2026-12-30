package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A 1.14 block hides its neighbours by its own answer, else when it has a collision box and a solid render layer. */
class Occlusion1144Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ((MappedRegistry<Block>) BuiltInRegistries.BLOCK).unfreeze(); // the test's blocks are never registered
    }

    static class Layered extends Block implements Layers1144.BlockSource {
        BlockLayer1144 layer = BlockLayer1144.SOLID;

        Layered(Properties p) {
            super(p);
        }

        @Override
        public BlockLayer1144 getRenderLayer() {
            return layer;
        }
    }

    static class Own extends Layered implements Occlusion1144.Source {
        Own(Properties p) {
            super(p);
        }

        @Override
        public boolean canOcclude(BlockState state) {
            return !Occlusion1144.superCanOcclude(this, state);
        }
    }

    private static BlockState applied(Block b) {
        b.defaultBlockState().initCache();
        Occlusion1144.apply(b);
        return b.defaultBlockState();
    }

    @Test
    void theRenderLayerDecides() {
        Layered b = new Layered(BlockBehaviour.Properties.of());
        assertTrue(applied(b).canOcclude());
        assertTrue(b.defaultBlockState().isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        b.layer = BlockLayer1144.CUTOUT; // a setter used after the constructor
        assertFalse(applied(b).canOcclude());
        assertFalse(b.defaultBlockState().isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), "the cached shapes follow");
        assertEquals(1, b.defaultBlockState().getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), "a full cube that is not solid dims light by one");
        b.layer = null;
        assertTrue(applied(b).canOcclude(), "no layer is the solid one");
    }

    @Test
    void theModsOwnMethodWinsAndMayAskMinecraft() {
        Own b = new Own(BlockBehaviour.Properties.of());
        assertFalse(applied(b).canOcclude());
        b.layer = BlockLayer1144.TRANSLUCENT;
        assertTrue(applied(b).canOcclude());
    }

    @Test
    void withoutACollisionBoxNothingIsHidden() {
        assertFalse(applied(new Layered(BlockBehaviour.Properties.of().noCollission())).canOcclude());
    }

    @Test
    void aVanillaClassKeepsIts1144Answer() {
        assertFalse(applied(new TransparentBlock(BlockBehaviour.Properties.of())).canOcclude());
        assertTrue(Occlusion1144.superCanOcclude(Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK.defaultBlockState()));
        assertFalse(Occlusion1144.superCanOcclude(Blocks.OAK_LEAVES, Blocks.OAK_LEAVES.defaultBlockState()));
        assertTrue(Occlusion1144.superCanOcclude(Blocks.OAK_STAIRS, Blocks.OAK_STAIRS.defaultBlockState()));
    }

    /** A plant right on BushBlock: no block of today's game is one, for the class is abstract. */
    static class Plant extends net.minecraft.world.level.block.BushBlock {
        Plant(Properties p) {
            super(p);
        }

        @Override
        protected com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.block.BushBlock> codec() {
            return null;
        }
    }

    static final class AskingPlant extends Plant implements Layers1144.BlockSource {
        AskingPlant(Properties p) {
            super(p);
        }

        @Override
        public BlockLayer1144 getRenderLayer() {
            return Layers1144.superBlockLayer(this);
        }
    }

    @Test
    void theNearestVanillaClassNamesTheLayer() {
        var plant = new Plant(BlockBehaviour.Properties.of());
        assertEquals(BlockLayer1144.CUTOUT, Layers1144.vanillaLayer(plant));
        assertEquals(BlockLayer1144.CUTOUT, Layers1144.blockLayer(new AskingPlant(BlockBehaviour.Properties.of())), "super.getRenderLayer()");
        assertFalse(applied(plant).canOcclude());
        assertEquals(BlockLayer1144.TRANSLUCENT, Layers1144.vanillaLayer(Blocks.RED_STAINED_GLASS), "glass, but stained");
        assertEquals(BlockLayer1144.TRANSLUCENT, Layers1144.vanillaLayer(Blocks.RED_STAINED_GLASS_PANE), "a pane, but stained");
        assertEquals(BlockLayer1144.CUTOUT_MIPPED, Layers1144.vanillaLayer(Blocks.IRON_BARS));
        assertEquals(BlockLayer1144.CUTOUT, Layers1144.vanillaLayer(Blocks.REDSTONE_TORCH));
        assertEquals(BlockLayer1144.CUTOUT, Layers1144.vanillaLayer(Blocks.RAIL));
        assertEquals(BlockLayer1144.CUTOUT, Layers1144.vanillaLayer(Blocks.REPEATER));
        assertEquals(BlockLayer1144.SOLID, Layers1144.vanillaLayer(Blocks.STONE));
        assertEquals(BlockLayer1144.SOLID, Layers1144.vanillaLayer(Blocks.OAK_STAIRS));
        assertEquals(BlockLayer1144.TRANSLUCENT, Layers1144.vanillaLayer(new net.minecraft.world.level.block.StairBlock(Blocks.ICE.defaultBlockState(),
                BlockBehaviour.Properties.of()) {}), "stairs answer for the block they are made of");
    }

    /** {@code new DoorBlock(...)} in a mod: the class is the game's, the name tells whose block it is. */
    @Test
    void aBlockMadeFromTheGamesClassIsItsModsByName() throws Exception {
        var field = org.kylebeep.legacyconnector.util.LegacyCallers.class.getDeclaredField("REGISTERED_BY");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var owners = (Map<String, String>) field.get(null);
        owners.put("oldglass", "1.14.4");
        owners.put("olderglass", "1.13.2");
        owners.put("newerglass", "1.15.2");
        try {
            assertTrue(Occlusion1144.oldBlock(TransparentBlock.class, "oldglass"));
            assertTrue(Occlusion1144.oldBlock(TransparentBlock.class, "olderglass"));
            assertFalse(Occlusion1144.oldBlock(TransparentBlock.class, "newerglass"));
            assertFalse(Occlusion1144.oldBlock(Blocks.GLASS));
        } finally {
            owners.keySet().removeAll(List.of("oldglass", "olderglass", "newerglass"));
        }
    }

    /** What a stone at the origin sees: {@code neighbour} on every side. */
    private record Beside(BlockState neighbour) implements BlockGetter {
        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return pos.equals(BlockPos.ZERO) ? Blocks.STONE.defaultBlockState() : neighbour;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public int getHeight() {
            return 16;
        }

        @Override
        public int getMinBuildHeight() {
            return 0;
        }
    }

    private static boolean stoneFaceDrawnBeside(BlockState neighbour) {
        return Block.shouldRenderFace(Blocks.STONE.defaultBlockState(), new Beside(neighbour), BlockPos.ZERO, Direction.EAST, BlockPos.ZERO.east());
    }

    @Test
    void aCutoutCubeLeavesNoHoleInItsNeighbour() {
        Layered glass = new Layered(BlockBehaviour.Properties.of());
        glass.layer = BlockLayer1144.CUTOUT;
        assertTrue(stoneFaceDrawnBeside(applied(glass)));
        assertFalse(stoneFaceDrawnBeside(applied(new Layered(BlockBehaviour.Properties.of()))), "a solid cube hides the face");
    }

    @Test
    void onlyBlocksOfOldModsAreAsked() {
        assertFalse(Occlusion1144.oldBlock(Block.class, "minecraft"));
        assertFalse(Occlusion1144.oldBlock(Layered.class, "minecraft"), "no translated jar");
    }
}
