package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemBlock;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.data.TestComponents;

/** DragonAPI writes an item for each old block without one, by the block's number and a name of its own ({@code minecraft:wheat_technical}). */
class TechnicalBlockItemsTest {
    /** The names 1.7.10 had both a block and an item for, that is not the block's, and the number of the block. */
    private static final Map<String, Integer> SHARED = Map.ofEntries(Map.entry("bed", 26), Map.entry("wheat", 59), Map.entry("wooden_door", 64),
            Map.entry("iron_door", 71), Map.entry("reeds", 83), Map.entry("cake", 92), Map.entry("nether_wart", 115), Map.entry("brewing_stand", 117),
            Map.entry("cauldron", 118), Map.entry("flower_pot", 140), Map.entry("skull", 144));

    @BeforeAll
    static void start() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        TestComponents.bindLegacyMeta();
    }

    @Test
    void theItemKeepsItsNameAndComesBackFromASave() {
        for (var e : SHARED.entrySet()) {
            String name = "minecraft:" + e.getKey();
            Item item = (Item) Item.itemRegistry.getObject(name);
            assertNotNull(item, name);
            Block block = (Block) Block.blockRegistry.getObject(name);
            assertEquals(e.getValue(), Block.getIdFromBlock(block), name);
            var modern = BuiltInRegistries.ITEM.getKey(ItemStack.mcc$toModern(new ItemStack(item, 1, 0)).getItem());

            Item.itemRegistry.addObject(e.getValue(), name + "_technical", new ItemBlock(block));

            assertSame(item, Item.itemRegistry.getObject(name), name);
            NBTTagCompound tag = new NBTTagCompound();
            new ItemStack(item, 1, 0).writeToNBT(tag);
            ItemStack read = ItemStack.loadItemStackFromNBT(tag);
            assertSame(item, read.getItem(), name);
            assertEquals(modern, BuiltInRegistries.ITEM.getKey(ItemStack.mcc$toModern(read).getItem()), name);
        }
    }

    /** A stack that was read as the block's item before this and saved again: the barrier that stands for it is not what it says it is. */
    @Test
    void aStackSavedAsTheStandInIsTheItemAgain() {
        NBTTagCompound tag = new NBTTagCompound();
        new ItemStack((Item) Item.itemRegistry.getObject("minecraft:wheat"), 3, 0).writeToNBT(tag);
        tag.setString("mcc:item", "minecraft:barrier");
        ItemStack read = ItemStack.loadItemStackFromNBT(tag);
        assertEquals("minecraft:wheat", BuiltInRegistries.ITEM.getKey(ItemStack.mcc$toModern(read).getItem()).toString());
    }

    @Test
    void aNameWithoutAModIsTheBlocksWhenItIsTheSame() {
        assertEquals("sfh:Slab", ItemBridge.directName("slab", "sfh:Slab"));
        assertEquals("minecraft:wheat_technical", ItemBridge.directName("minecraft:wheat_technical", "minecraft:wheat"));
        assertEquals("minecraft:other", ItemBridge.directName("other", "sfh:slab"));
    }
}
