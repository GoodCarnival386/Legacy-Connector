package org.kylebeep.legacyconnector.v1_14_4.migrate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * 1.14's block and fluid render layers (1.15 replaced {@code Block.getRenderLayer()} with {@code RenderTypeLookup.setRenderLayer}, NeoForge 1.21.1 with the
 * block's chunk render types). A 1.14.4 class that overrides one of the methods below is marked with the matching interface ({@code mark:} rows of
 * forward/1.14.4/mc-bridges.tsv); {@link LayersClient1144} asks the interface once at client setup and sets the render type. Calls of the methods that
 * reach Minecraft's own implementation come here (forward/1.14.4/mc-calls.tsv). Server-safe: no client class is named.
 */
public final class Layers1144 {
    private Layers1144() {}

    /** A block class that overrides 1.14's {@code Block.getRenderLayer()}. */
    public interface BlockSource {
        BlockLayer1144 getRenderLayer();
    }

    /** A block class that overrides Forge 28's {@code Block.canRenderInLayer(state, layer)}. */
    public interface BlockLayerTest {
        boolean canRenderInLayer(BlockState state, BlockLayer1144 layer);
    }

    /** A fluid class that overrides 1.14's {@code Fluid.getRenderLayer()}. */
    public interface FluidSource {
        BlockLayer1144 getRenderLayer();
    }

    /**
     * The classes whose {@code getRenderLayer()} was not solid, by today's names: read in the bytecode of 1.14.4 (47 classes), where 1.13.2's answered the same.
     * Glass and the abstract glass block are one class today, and the torches and fires have a common one.
     * In a class of its own, made at the first question: a mod may reach this class while mixins are still prepared, and no block class may be loaded then.
     */
    private static final class Vanilla {
        static final Map<Class<?>, BlockLayer1144> LAYERS = new HashMap<>();

        static {
            for (Class<?> c : List.<Class<?>>of(BambooSaplingBlock.class, BambooStalkBlock.class, BaseCoralPlantTypeBlock.class, BaseRailBlock.class, BeaconBlock.class,
                    BedBlock.class, BrewingStandBlock.class, BushBlock.class, CactusBlock.class, CampfireBlock.class, ChorusFlowerBlock.class,
                    ChorusPlantBlock.class, CocoaBlock.class, ConduitBlock.class, DiodeBlock.class, DoorBlock.class, EndRodBlock.class,
                    BaseFireBlock.class, FlowerPotBlock.class, TransparentBlock.class, KelpBlock.class, KelpPlantBlock.class, LadderBlock.class,
                    LanternBlock.class, RedStoneWireBlock.class, ScaffoldingBlock.class, SpawnerBlock.class, StonecutterBlock.class,
                    SugarCaneBlock.class, BaseTorchBlock.class, TrapDoorBlock.class, TurtleEggBlock.class, VineBlock.class, WebBlock.class)) LAYERS.put(c, BlockLayer1144.CUTOUT);
            for (Class<?> c : List.<Class<?>>of(GrassBlock.class, HopperBlock.class, IronBarsBlock.class, TripWireHookBlock.class, LeavesBlock.class)) LAYERS.put(c, BlockLayer1144.CUTOUT_MIPPED);
            for (Class<?> c : List.<Class<?>>of(BubbleColumnBlock.class, IceBlock.class, NetherPortalBlock.class, SlimeBlock.class, StainedGlassBlock.class,
                    StainedGlassPaneBlock.class, TripWireBlock.class)) LAYERS.put(c, BlockLayer1144.TRANSLUCENT);
        }
    }

    /** The layer 1.14.4's game class answered, itself or from the nearest class above it that did. */
    static BlockLayer1144 classLayer(Class<?> vanilla) {
        for (Class<?> c = vanilla; c != null; c = c.getSuperclass()) {
            BlockLayer1144 layer = Vanilla.LAYERS.get(c);
            if (layer != null) return layer;
        }
        return BlockLayer1144.SOLID;
    }

    /** What the vanilla classes a block extends answered in 1.13.2 and 1.14.4: the nearest one's word, solid without any. A stair block asked the block it is made of. */
    static BlockLayer1144 vanillaLayer(Block block) {
        for (Class<?> c = block.getClass(); c != null && c != Block.class; c = c.getSuperclass()) {
            if (c == StairBlock.class) return blockLayer(((StairBlock) block).baseState.getBlock());
            BlockLayer1144 layer = Vanilla.LAYERS.get(c);
            if (layer != null) return layer;
        }
        return BlockLayer1144.SOLID;
    }

    /** {@code block.getRenderLayer()} on any block: the mod's answer when its class overrides it, else that of the vanilla class it extends. */
    public static BlockLayer1144 blockLayer(Block block) {
        if (block instanceof BlockSource s) {
            BlockLayer1144 l = s.getRenderLayer();
            return l != null ? l : BlockLayer1144.SOLID;
        }
        return vanillaLayer(block);
    }

    /** {@code super.getRenderLayer()} in a block: what the vanilla class above it answered (calling the mod's override again would recurse). */
    public static BlockLayer1144 superBlockLayer(Object block) {
        return block instanceof Block b ? vanillaLayer(b) : BlockLayer1144.SOLID;
    }

    /** Forge 28's {@code block.canRenderInLayer(state, layer)}: the block's own test, else whether the layer is the block's render layer. */
    public static boolean canRenderInLayer(Block block, BlockState state, BlockLayer1144 layer) {
        if (block instanceof BlockLayerTest t) return t.canRenderInLayer(state, layer);
        return blockLayer(block) == layer;
    }

    /** Forge 28's {@code state.canRenderInLayer(layer)}: a 1.14 block's own answer; on a client another block's render types, solid elsewhere. */
    public static boolean canRenderInLayer(BlockState state, BlockLayer1144 layer) {
        Block block = state.getBlock();
        if (!(block instanceof BlockLayerTest) && !(block instanceof BlockSource) && net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            return LayersClient1144.isDrawnIn(state, layer);
        }
        return canRenderInLayer(block, state, layer);
    }

    /** {@code super.canRenderInLayer(state, layer)}: Forge 28's default, {@code getRenderLayer() == layer} (dispatched: the mod's layer method counts). */
    public static boolean superCanRenderInLayer(Object block, BlockState state, BlockLayer1144 layer) {
        return block instanceof Block b ? blockLayer(b) == layer : layer == BlockLayer1144.SOLID;
    }

    /** {@code fluid.getRenderLayer()}: the mod's answer when its class overrides it; water is translucent, every other fluid solid (1.14's values). */
    public static BlockLayer1144 fluidLayer(Fluid fluid) {
        if (fluid instanceof FluidSource s) {
            BlockLayer1144 l = s.getRenderLayer();
            if (l != null) return l;
        }
        return defaultFluidLayer(fluid);
    }

    /** {@code super.getRenderLayer()} in a fluid. */
    public static BlockLayer1144 superFluidLayer(Object fluid) {
        return fluid instanceof Fluid f ? defaultFluidLayer(f) : BlockLayer1144.SOLID;
    }

    private static BlockLayer1144 defaultFluidLayer(Fluid fluid) {
        return fluid.isSame(Fluids.WATER) ? BlockLayer1144.TRANSLUCENT : BlockLayer1144.SOLID;
    }
}
