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
        for (String name : List.of("redstone_wire", "powered_repeater", "unpowered_repeater", "stone", "wooden_door")) ReplacedBlocks1122.forget(name);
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
}
