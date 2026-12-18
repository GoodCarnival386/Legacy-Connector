package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBlock;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122BlockItem;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122Item;

/**
 * Forge 1.12's registries allowed overrides (blocks and items): a later registration under a taken name replaced the entry, kept its numeric
 * id and made the first one's delegate answer the replacement. The modern block or item made for the first object then runs the
 * replacement; no second modern entry is registered.
 */
class RegistryOverride1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        blockWasFrozen = frozen(BuiltInRegistries.BLOCK);
        itemWasFrozen = frozen(BuiltInRegistries.ITEM);
        if (BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        if (BuiltInRegistries.ITEM instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static boolean blockWasFrozen;
    private static boolean itemWasFrozen;

    /** A frozen MappedRegistry has no map of unregistered intrusive holders (freeze() drops it, unfreeze() makes a new one). */
    private static boolean frozen(net.minecraft.core.Registry<?> registry) {
        return registry instanceof net.minecraft.core.MappedRegistry<?> r && r.unregisteredIntrusiveHolders == null;
    }

    /**
     * Leave the registries as this class found them: other test classes of this JVM (the 1.6.4 and 1.7.10 swap tests) unfreeze the block
     * registry for good and may leave unregistered test blocks behind, which freeze() would reject; those are not this class's to judge.
     */
    @org.junit.jupiter.api.AfterAll
    static void freezeAgain() {
        restore(BuiltInRegistries.BLOCK, blockWasFrozen);
        restore(BuiltInRegistries.ITEM, itemWasFrozen);
    }

    private static void restore(net.minecraft.core.Registry<?> registry, boolean wasFrozen) {
        if (!wasFrozen || !(registry instanceof net.minecraft.core.MappedRegistry<?> r)) return;
        if (r.unregisteredIntrusiveHolders != null) r.unregisteredIntrusiveHolders.clear();
        r.freeze();
    }

    /** The first mod's block: soft, overrides nothing. */
    static class Node extends Block {
        Node() {
            super(Material.ROCK);
            setHardness(1.0F);
        }
    }

    /** The other mod's replacement: harder, lit, and it answers right clicks. */
    static class ExtendedNode extends Node {
        int activations;

        ExtendedNode() {
            setHardness(5.0F);
            setLightLevel(0.5F);
        }

        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side,
                float hitX, float hitY, float hitZ) {
            activations++;
            return true;
        }
    }

    /** A replacement that has tile entities: the plain modern block made for the first cannot create them. */
    static class TileNode extends Node {
        @Override
        public boolean hasTileEntity(IBlockState state) {
            return true;
        }
    }

    private static int modernBlocks() {
        return BuiltInRegistries.BLOCK.size();
    }

    @Test
    void aLaterBlockReplacesTheEntryAndTheModernBlockRunsIt() {
        var name = new ResourceLocation("lcoverride", "node");
        Block first = new Node().setRegistryName(name);
        Registries1122.BLOCKS.register(first);
        var modern = BlockBridge1122.modern(first);
        assertTrue(modern instanceof Legacy1122Block);
        int id = Registries1122.BLOCKS.getID(first);
        int before = modernBlocks();

        ExtendedNode second = new ExtendedNode();
        second.setRegistryName(name);
        Registries1122.BLOCKS.register(second);

        // the name, the old numeric id and GameRegistry.findRegistry answer the replacement
        assertSame(second, Registries1122.BLOCKS.getValue(name));
        assertEquals(id, Registries1122.BLOCKS.getID(second));
        assertSame(second, Registries1122.BLOCKS.getValue(id));
        assertNull(Registries1122.BLOCKS.getKey(first));
        assertSame(second, legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.findRegistry(Block.class).getValue(name));
        // the first one's delegate follows (Forge's changeReference)
        assertSame(second, first.delegate.get());
        // no second modern block; the first one now runs the replacement, with its hardness and light
        assertEquals(before, modernBlocks());
        assertSame(modern, BlockBridge1122.modern(second));
        assertSame(modern, second.mcc$modern);
        assertSame(second, ((Legacy1122Block) modern).legacy());
        assertEquals(5.0F, modern.defaultBlockState().destroySpeed);
        assertEquals(7, modern.defaultBlockState().getLightEmission());
        assertTrue(BlockBridge1122.modBlocks().contains(second));
        assertTrue(BlockBridge1122.modBlocks().stream().noneMatch(b -> b == first));
        // a state of the replacement places the same modern block, and that block reads back as the replacement
        assertSame(modern, StatesBridge1122.toModern(second.getDefaultState()).getBlock());
        assertSame(second, StatesBridge1122.legacyBlock(modern.defaultBlockState()));
    }

    @Test
    void theSameObjectAgainIsANoOp() {
        var name = new ResourceLocation("lcoverride", "again");
        Block block = new Node().setRegistryName(name);
        Registries1122.BLOCKS.register(block);
        int id = Registries1122.BLOCKS.getID(block);
        int before = modernBlocks();
        Registries1122.BLOCKS.register(block);
        assertSame(block, Registries1122.BLOCKS.getValue(name));
        assertEquals(id, Registries1122.BLOCKS.getID(block));
        assertSame(block, block.delegate.get());
        assertEquals(before, modernBlocks());
    }

    @Test
    void theFirstBlocksItemBecomesTheReplacements() {
        var name = new ResourceLocation("lcoverride", "with_item");
        Block first = new Node().setRegistryName(name);
        Registries1122.BLOCKS.register(first);
        ItemBlock item = new ItemBlock(first);
        item.setRegistryName(name);
        Registries1122.ITEMS.register(item);
        Block second = new ExtendedNode().setRegistryName(name);
        Registries1122.BLOCKS.register(second);
        // Forge's BlockCallbacks.onAdd: blockToItem.forcePut(newBlock, oldItem)
        assertSame(item, ItemBridge1122.itemOf(second));
        assertSame(item, legacyconnector.v1_12_2.net.minecraftforge.registries.GameData.getBlockItemMap().get(second));
    }

    @Test
    void aLaterItemReplacesTheEntryAndTheModernItemRunsIt() {
        var name = new ResourceLocation("lcoverride", "gear");
        Item first = new Item().setRegistryName(name);
        Registries1122.ITEMS.register(first);
        var modern = ItemBridge1122.modern(first, 0);
        assertTrue(modern instanceof Legacy1122Item);
        int id = Registries1122.ITEMS.getID(first);
        int before = BuiltInRegistries.ITEM.size();

        Item second = new Item().setRegistryName(name);
        Registries1122.ITEMS.register(second);

        assertSame(second, Registries1122.ITEMS.getValue(name));
        assertEquals(id, Registries1122.ITEMS.getID(second));
        assertSame(second, Registries1122.ITEMS.getValue(id));
        assertSame(second, first.delegate.get());
        assertEquals(before, BuiltInRegistries.ITEM.size());
        assertSame(modern, ItemBridge1122.modern(second, 0));
        assertSame(second, ((Legacy1122Item) modern).legacy());
        assertSame(modern, second.mcc$modern);
        // stacks of the first object (a field a mod filled before the override) still convert to the same modern item
        assertSame(modern, ItemBridge1122.modern(first, 0));
        assertTrue(ItemBridge1122.modItems().contains(second));
        assertTrue(ItemBridge1122.modItems().stream().noneMatch(i -> i == first));
    }

    @Test
    void aReplacingItemBlockTakesItsBlocksItem() {
        var blockName = new ResourceLocation("lcoverride", "crate");
        Block block = new Node().setRegistryName(blockName);
        Registries1122.BLOCKS.register(block);
        ItemBlock first = new ItemBlock(block);
        first.setRegistryName(blockName);
        Registries1122.ITEMS.register(first);
        var modern = ItemBridge1122.modern(first, 0);
        assertTrue(modern instanceof Legacy1122BlockItem);

        ItemBlock second = new ItemBlock(block);
        second.setRegistryName(blockName);
        Registries1122.ITEMS.register(second);

        assertSame(second, Registries1122.ITEMS.getValue(blockName));
        assertSame(second, ((Legacy1122BlockItem) modern).legacy());
        // Forge's ItemCallbacks.onAdd: the replacement's block gets it
        assertSame(second, ItemBridge1122.itemOf(block));
        assertSame(second, legacyconnector.v1_12_2.net.minecraftforge.registries.GameData.getBlockItemMap().get(block));
        assertNull(ItemBridge1122.itemLimits(modern, second));
    }

    @Test
    void whatTheModernHostCannotFollowIsReported() {
        var name = new ResourceLocation("lcoverride", "limits");
        Block first = new Node().setRegistryName(name);
        Registries1122.BLOCKS.register(first);
        var modern = BlockBridge1122.modern(first);
        assertNull(BlockBridge1122.hostLimits(modern, first, new ExtendedNode()));
        String limits = BlockBridge1122.hostLimits(modern, first, new TileNode());
        assertNotNull(limits);
        assertTrue(limits.contains("tile entities"), limits);
        // a plain item cannot take over a block item
        ItemBlock item = new ItemBlock(first);
        item.setRegistryName(name);
        Registries1122.ITEMS.register(item);
        assertNotNull(ItemBridge1122.itemLimits(ItemBridge1122.modern(item, 0), new Item()));
    }
}
