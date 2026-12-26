package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRedstoneWire;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Forge 1.12.2 had one block per name: a mod's dust, repeater or stone under a vanilla name was what the vanilla item placed (read from ItemRedstone,
 * ItemBlockSpecial and the item transformers of Forge 1.12.2).
 */
class ReplacedBlocks1122Test {
    private static final List<String> NAMES = List.of("redstone_wire", "powered_repeater", "unpowered_repeater", "stone", "wooden_door", "stone_slab",
            "snow_layer", "wheat", "pumpkin_stem", "nether_wart", "carrots", "cocoa", "waterlily");

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterEach
    void restore() {
        for (String name : NAMES) ReplacedBlocks1122.forget(name);
    }

    @Test
    void theVanillaItemPlacesTheModsBlock() {
        assertNull(ReplacedBlocks1122.placer(Items.REDSTONE));
        var dust = new BlockRedstoneWire();
        ReplacedBlocks1122.replaced("redstone_wire", dust);
        assertSame(dust, assertInstanceOf(ReplacedBlocks1122.Dust.class, ReplacedBlocks1122.placer(Items.REDSTONE)).dust);
        assertNull(ReplacedBlocks1122.placer(Items.REPEATER));
        assertNull(ReplacedBlocks1122.placer(Items.STICK));
    }

    @Test
    void aRepeaterIsPlacedUnpowered() {
        Block powered = new Block(Material.CIRCUITS), unpowered = new Block(Material.CIRCUITS);
        ReplacedBlocks1122.replaced("powered_repeater", powered);
        assertNull(ReplacedBlocks1122.placer(Items.REPEATER));
        ReplacedBlocks1122.replaced("unpowered_repeater", unpowered);
        var placer = assertInstanceOf(ReplacedBlocks1122.Placer.class, ReplacedBlocks1122.placer(Items.REPEATER));
        assertSame(unpowered, placer.getBlock());
        assertEquals(0, placer.meta);
    }

    @Test
    void aSubtypeOfAReplacedBlockKeepsItsMetadata() {
        ReplacedBlocks1122.replaced("stone", new Block(Material.ROCK));
        assertEquals(0, assertInstanceOf(ReplacedBlocks1122.Placer.class, ReplacedBlocks1122.placer(Items.STONE)).meta);
        assertEquals(1, assertInstanceOf(ReplacedBlocks1122.Placer.class, ReplacedBlocks1122.placer(Items.GRANITE)).meta);
    }

    @Test
    void aDoorKeepsItsOwnItem() {
        ReplacedBlocks1122.replaced("wooden_door", new Block(Material.WOOD));
        assertNull(ReplacedBlocks1122.placer(Items.OAK_DOOR));
    }

    /** ItemSlab joins halves, ItemSnow adds a layer, ItemSeeds and ItemSeedFood ask the soil, ItemDye the log, ItemLilyPad the water. */
    @Test
    void anItemWithPlacementOfItsOwnKeepsIt() {
        for (String name : NAMES.subList(5, NAMES.size())) ReplacedBlocks1122.replaced(name, new Block(Material.PLANTS));
        for (var item : List.of(Items.SMOOTH_STONE_SLAB, Items.SNOW, Items.WHEAT_SEEDS, Items.PUMPKIN_SEEDS, Items.NETHER_WART, Items.CARROT, Items.COCOA_BEANS,
                Items.LILY_PAD)) assertNull(ReplacedBlocks1122.placer(item), item.toString());
    }

    /** ItemRedstone hands World.mayPlace the player: with none there, Forge would fire a place event nobody caused. */
    @Test
    void dustIsPlacedByThePlayer() {
        var asked = new java.util.ArrayList<legacyconnector.v1_12_2.net.minecraft.entity.Entity>();
        var world = new legacyconnector.v1_12_2.net.minecraft.world.World((net.minecraft.world.level.LevelAccessor) null) {
            @Override
            public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState getBlockState(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
                return new Block(Material.ROCK).getDefaultState();
            }

            @Override
            public boolean mayPlace(Block block, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, boolean skip,
                    legacyconnector.v1_12_2.net.minecraft.util.EnumFacing side, legacyconnector.v1_12_2.net.minecraft.entity.Entity placer) {
                asked.add(placer);
                return false;
            }
        };
        var player = new Builder();
        var used = new ReplacedBlocks1122.Dust(new BlockRedstoneWire()).onItemUse(player, world, new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(0, 64, 0),
                legacyconnector.v1_12_2.net.minecraft.util.EnumHand.MAIN_HAND, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP, 0.5F, 1, 0.5F);
        assertSame(legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.FAIL, used);
        assertEquals(List.of(player), asked);
    }

    private static final class Builder extends legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer {
        Builder() {
            super(null, null);
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.item.ItemStack getHeldItem(legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
            return legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY;
        }

        @Override
        public boolean canPlayerEdit(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing,
                legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
            return true;
        }
    }

    /** ItemLeaves.getMetadata of 1.12.2 adds 4: what a player places does not decay. */
    @Test
    void leavesAPlayerPlacesDoNotDecay() {
        assertEquals(6, new ReplacedBlocks1122.Placer(new testmod1122.Trodden1122.Leaves(), 2).mcc$placedMeta(null));
        assertEquals(2, new ReplacedBlocks1122.Placer(new Block(Material.ROCK), 2).mcc$placedMeta(null));
    }
}
