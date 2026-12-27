package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBlock;
import legacyconnector.v1_12_2.net.minecraft.item.ItemDoor;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's own items have the class 1.12.2's Item.registerItems made them with, and answer as it did. */
class VanillaItemClasses1122Test {
    private static final String[][] CLASSES = {
            {"ItemMultiTexture", "stone dirt planks sapling sand log log2 sponge sandstone yellow_flower red_flower monster_egg stonebrick cobblestone_wall quartz_block "
                    + "double_plant prismarine red_sandstone"},
            {"ItemCloth", "wool stained_hardened_clay carpet stained_glass stained_glass_pane concrete concrete_powder"},
            {"ItemSlab", "stone_slab stone_slab2 wooden_slab purpur_slab"}, {"ItemLeaves", "leaves leaves2"}, {"ItemColored", "grass tallgrass vine"},
            {"ItemLilyPad", "waterlily"}, {"ItemSnow", "snow_layer"}, {"ItemAnvilBlock", "anvil"}, {"ItemPiston", "piston sticky_piston"},
            {"ItemShulkerBox", "white_shulker_box purple_shulker_box black_shulker_box"},
            {"ItemCoal", "coal"}, {"ItemSoup", "mushroom_stew rabbit_stew beetroot_soup"}, {"ItemHangingEntity", "painting item_frame"}, {"ItemAppleGold", "golden_apple"},
            {"ItemSign", "sign"}, {"ItemDoor", "wooden_door iron_door spruce_door birch_door jungle_door acacia_door dark_oak_door"},
            {"ItemMinecart", "minecart chest_minecart furnace_minecart tnt_minecart hopper_minecart command_block_minecart"}, {"ItemRedstone", "redstone"},
            {"ItemBoat", "boat spruce_boat birch_boat jungle_boat acacia_boat dark_oak_boat"}, {"ItemBucketMilk", "milk_bucket"}, {"ItemBook", "book"},
            {"ItemEgg", "egg"}, {"ItemClock", "clock"}, {"ItemFishFood", "fish cooked_fish"}, {"ItemDye", "dye"}, {"ItemBed", "bed"}, {"ItemEnderPearl", "ender_pearl"},
            {"ItemEnderEye", "ender_eye"}, {"ItemExpBottle", "experience_bottle"}, {"ItemFireball", "fire_charge"}, {"ItemSkull", "skull"},
            {"ItemSimpleFoiled", "nether_star"}, {"ItemFirework", "fireworks"}, {"ItemFireworkCharge", "firework_charge"}, {"ItemBanner", "banner"},
            {"ItemEndCrystal", "end_crystal"}, {"ItemChorusFruit", "chorus_fruit"}, {"ItemArrow", "arrow"}, {"ItemTippedArrow", "tipped_arrow"},
            {"ItemSpectralArrow", "spectral_arrow"}, {"ItemKnowledgeBook", "knowledge_book"}};

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Item item(String name) {
        return assertNotNullItem(name, Item.getByNameOrId("minecraft:" + name));
    }

    private static Item assertNotNullItem(String name, Item item) {
        assertNotNull(item, name);
        return item;
    }

    @Test
    void eachHasTheClassItWasRegisteredWith() {
        List<String> wrong = new ArrayList<>();
        for (String[] row : CLASSES) for (String name : row[1].split(" ")) {
            Item item = item(name);
            if (!item.getClass().getSimpleName().equals(row[0])) wrong.add(name + " is " + item.getClass().getSimpleName() + ", was " + row[0]);
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void theItemAModFindsIsTheOneAStackHas() {
        for (String[] row : CLASSES) for (String name : row[1].split(" ")) {
            var stack = new ItemStack(item(name));
            var back = Stacks1122.fromModern(Stacks1122.toModern(stack));
            assertEquals(item(name), back.getItem(), name);
        }
    }

    /** What a mod does that places a block from a stack: block.getStateForPlacement(..., item.getMetadata(stack.getMetadata()), ...). */
    @Test
    void aBlockItemSaysWhichMetadataItPlaces() {
        assertEquals(14, item("wool").getMetadata(14));
        assertEquals(3, item("planks").getMetadata(3));
        assertEquals(5, item("stone_slab").getMetadata(5));
        assertEquals(2 | 4, item("leaves").getMetadata(2));
        assertEquals(1 << 2, item("anvil").getMetadata(1));
        assertEquals(7, item("piston").getMetadata(0));
        assertEquals(0, item("cobblestone").getMetadata(3));
    }

    @Test
    void theStackKeepsItsOwnDamage() {
        assertEquals(2, new ItemStack(item("leaves"), 1, 2).getMetadata());
        assertEquals(1, new ItemStack(item("anvil"), 1, 1).getMetadata());
        assertEquals(0, new ItemStack(item("piston")).getMetadata());
        // the same for a mod that asks the item itself
        assertEquals(2, item("leaves").getMetadata(new ItemStack(item("leaves"), 1, 2)));
        assertEquals(0, item("piston").getMetadata(new ItemStack(item("piston"))));
    }

    @Test
    void theNamesAreTheTables() {
        assertEquals("tile.cloth.red", new ItemStack(item("wool"), 1, 14).getUnlocalizedName());
        assertEquals("tile.wood.jungle", new ItemStack(item("planks"), 1, 3).getUnlocalizedName());
        assertEquals("tile.stoneSlab.brick", new ItemStack(item("stone_slab"), 1, 4).getUnlocalizedName());
        assertEquals("tile.leaves.birch", new ItemStack(item("leaves"), 1, 2).getUnlocalizedName());
        assertEquals("item.charcoal", new ItemStack(item("coal"), 1, 1).getUnlocalizedName());
        assertEquals("item.skull.creeper", new ItemStack(item("skull"), 1, 4).getUnlocalizedName());
        assertEquals("item.redstone", new ItemStack(item("redstone")).getUnlocalizedName());
    }

    @Test
    void doorsAndBannersKnowTheirBlocks() {
        assertInstanceOf(ItemDoor.class, item("iron_door"));
        assertEquals(legacyconnector.v1_12_2.net.minecraft.init.Blocks.STANDING_BANNER, assertInstanceOf(ItemBlock.class, item("banner")).getBlock());
        assertEquals(legacyconnector.v1_12_2.net.minecraft.init.Blocks.WOOL, Item.getItemFromBlock(legacyconnector.v1_12_2.net.minecraft.init.Blocks.WOOL) instanceof ItemBlock b ? b.getBlock() : null);
    }

    @Test
    void stackSizesAndFoods() {
        assertEquals(16, item("egg").getItemStackLimit());
        assertEquals(16, item("sign").getItemStackLimit());
        assertEquals(16, item("banner").getItemStackLimit());
        assertEquals(1, item("white_shulker_box").getItemStackLimit());
        assertEquals(1, item("knowledge_book").getItemStackLimit());
        assertEquals(64, item("skull").getItemStackLimit());
        var apple = (legacyconnector.v1_12_2.net.minecraft.item.ItemFood) item("golden_apple");
        assertEquals(4, apple.getHealAmount(new ItemStack(apple)));
        assertEquals(1.2F, apple.getSaturationModifier(new ItemStack(apple)), 1.0E-4F);
        var fish = (legacyconnector.v1_12_2.net.minecraft.item.ItemFood) item("cooked_fish");
        assertEquals(6, fish.getHealAmount(new ItemStack(fish, 1, 1)));
    }
}
