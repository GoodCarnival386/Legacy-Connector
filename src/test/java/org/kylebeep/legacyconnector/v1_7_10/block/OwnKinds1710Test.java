package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.EnumAction;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Broken1710;
import testmod1710.OwnKinds1710;

/** What a mod's leaves, crops, ores, chests, cakes, doors, tall plants and potions inherit from 1.7.10's classes (read from its bytecode). */
class OwnKinds1710Test {
    private final Broken1710.Yard yard = new Broken1710.Yard();

    @BeforeAll
    static void boot() {
        GameForTests.entities();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void clear() {
        OwnKinds1710.DROPS.clear();
    }

    private static long count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(s -> s.getItem() == item).mapToInt(ItemStack::mcc$count).sum();
    }

    @Test
    void oneLeafInTwentyGivesASapling() {
        var leaves = new OwnKinds1710.Leaves();
        yard.rand = new OwnKinds1710.Dice(1);
        assertEquals(List.of(), leaves.getDrops(yard, 0, 64, 0, 0, 0));
        assertEquals(200, leaves.extra);
        yard.rand = new OwnKinds1710.Dice(0);
        assertEquals(1, count(leaves.getDrops(yard, 0, 64, 0, 0, 0), Items.stick));
        leaves.getDrops(yard, 0, 64, 0, 0, 3);
        assertEquals(120, leaves.extra);
        assertEquals(20, leaves.func_150123_b(3));
        assertEquals(40, new OwnKinds1710.JungleLeaves().func_150123_b(3));
        assertEquals(20, new OwnKinds1710.JungleLeaves().func_150123_b(2));
    }

    @Test
    void aRipeCropTellsItsSeeds() {
        var crop = new OwnKinds1710.Crop();
        yard.rand = new OwnKinds1710.Dice(0);
        var ripe = crop.getDrops(yard, 0, 64, 0, 7, 2);
        assertEquals(1, count(ripe, Items.coal));
        assertEquals(5, count(ripe, Items.stick));
        assertEquals(0, count(crop.getDrops(yard, 0, 64, 0, 7, 0), Items.poisonous_potato));
        yard.rand = new OwnKinds1710.Dice(14);
        assertEquals(0, count(crop.getDrops(yard, 0, 64, 0, 7, 2), Items.stick));
    }

    @Test
    void breakingACropGivesThreeSeedsAtMost() {
        yard.rand = new OwnKinds1710.Dice(0);
        new OwnKinds1710.Crop().dropBlockAsItemWithChance(yard, 0, 64, 0, 7, 1.0F, 3);
        assertEquals(3, count(OwnKinds1710.DROPS, Items.stick));
        assertEquals(1, count(OwnKinds1710.DROPS, Items.coal));
    }

    @Test
    void fortuneMultipliesAnOresDrops() {
        var ore = new OwnKinds1710.Ore();
        assertEquals(2, ore.quantityDroppedWithBonus(0, new OwnKinds1710.Dice(9)));
        assertEquals(2, ore.quantityDroppedWithBonus(3, new OwnKinds1710.Dice(0)));
        assertEquals(2, ore.quantityDroppedWithBonus(3, new OwnKinds1710.Dice(1)));
        assertEquals(8, ore.quantityDroppedWithBonus(3, new OwnKinds1710.Dice(9)));
        assertEquals(0, ore.getExpDrop(yard, 0, 0));
    }

    @Test
    void aSpawnerGivesExperience() {
        var spawner = new OwnKinds1710.Spawner();
        for (int i = 0; i < 200; i++) {
            int points = spawner.getExpDrop(yard, 0, 0);
            assertTrue(points >= 15 && points <= 43, "points " + points);
        }
    }

    private static OwnKinds1710.Room room() throws ReflectiveOperationException {
        return new OwnKinds1710.Room(BlocksLevel.of(Map.of()).withWorldData());
    }

    @Test
    void aBrokenChestSpillsAndTellsItsNeighbours() throws ReflectiveOperationException {
        var room = room();
        var chest = new OwnKinds1710.Chest(0);
        var tile = new TileEntityChest();
        tile.setInventorySlotContents(3, new ItemStack(Items.diamond, 64));
        tile.setInventorySlotContents(8, new ItemStack(Items.stick, 5));
        room.blocks.put(List.of(0, 64, 0), chest);
        room.tiles.put(List.of(0, 64, 0), tile);
        assertTrue(chest.hasComparatorInputOverride());
        assertEquals(1, chest.getComparatorInputOverride(room, 0, 64, 0, 0));
        chest.breakBlock(room, 0, 64, 0, chest, 0);
        assertEquals(64, count(room.piles, Items.diamond));
        assertEquals(5, count(room.piles, Items.stick));
        assertTrue(room.piles.stream().allMatch(s -> s.mcc$count() <= 30), room.piles.stream().map(s -> "" + s.mcc$count()).collect(Collectors.joining(" ")));
        assertEquals(1, room.told);
        assertNull(room.getTileEntity(0, 64, 0));
    }

    @Test
    void aTrappedChestGivesPowerForEachViewer() throws ReflectiveOperationException {
        var room = room();
        var tile = new TileEntityChest(1);
        tile.numPlayersUsing = 2;
        room.tiles.put(List.of(0, 64, 0), tile);
        var trapped = new OwnKinds1710.Chest(1);
        assertTrue(trapped.canProvidePower());
        assertEquals(2, trapped.isProvidingWeakPower(room, 0, 64, 0, 4));
        assertEquals(2, trapped.isProvidingStrongPower(room, 0, 64, 0, 1));
        assertEquals(0, trapped.isProvidingStrongPower(room, 0, 64, 0, 2));
        assertEquals(0, new OwnKinds1710.Chest(0).isProvidingWeakPower(room, 0, 64, 0, 4));
    }

    /** BlockChest.canPlaceBlockAt looks at the chests beside it only: a mod asks it before it puts a chest where another block stands. */
    @Test
    void aChestMayTakeAnotherBlocksPlace() throws ReflectiveOperationException {
        var room = room();
        room.blocks.put(List.of(0, 64, 0), Blocks.stone);
        assertTrue(Blocks.chest.canPlaceBlockAt(room, 0, 64, 0));
        assertTrue(new OwnKinds1710.Chest(0).canPlaceBlockAt(room, 0, 64, 0));
        assertFalse(Blocks.stone.canPlaceBlockAt(room, 0, 64, 0));
    }

    @Test
    void chestsStandInPairsAndReachToEachOther() throws ReflectiveOperationException {
        var room = room();
        var chest = new OwnKinds1710.Chest(0);
        assertEquals(22, chest.getRenderType());
        assertFalse(chest.isOpaqueCube());
        assertTrue(chest.canPlaceBlockAt(room, 0, 64, 0));
        room.blocks.put(List.of(1, 64, 0), chest);
        assertTrue(chest.canPlaceBlockAt(room, 0, 64, 0));
        room.blocks.put(List.of(2, 64, 0), chest);
        assertFalse(chest.canPlaceBlockAt(room, 0, 64, 0));
        chest.setBlockBoundsBasedOnState(room, 1, 64, 0);
        assertEquals(1.0D, chest.getBlockBoundsMaxX());
        assertEquals(0.0625D, chest.getBlockBoundsMinX());
        chest.setBlockBoundsBasedOnState(room, 2, 64, 0);
        assertEquals(0.0D, chest.getBlockBoundsMinX());
        assertEquals(0.875D, chest.getBlockBoundsMaxY());
    }

    @Test
    void aCakeIsEatenWithEitherClickAndNeverDrops() throws ReflectiveOperationException {
        var cake = new OwnKinds1710.Cake();
        var guest = OwnKinds1710.Guest.make();
        yard.setBlock(0, 64, 0, cake, 0, 3);
        cake.onBlockClicked(yard, 0, 64, 0, guest);
        assertEquals(1, yard.getBlockMetadata(0, 64, 0));
        cake.setBlockBoundsBasedOnState(yard, 0, 64, 0);
        assertEquals(0.1875D, cake.getBlockBoundsMinX());
        assertEquals(0.5D, cake.getBlockBoundsMaxY());
        assertEquals(64.4375D, cake.getCollisionBoundingBoxFromPool(yard, 0, 64, 0).maxY);
        assertEquals(64.5D, cake.getSelectedBoundingBoxFromPool(yard, 0, 64, 0).maxY);
        assertEquals(0, cake.quantityDropped(yard.rand));
        assertNull(cake.getItemDropped(0, yard.rand, 0));
        assertSame(Items.cake, cake.getItem(yard, 0, 64, 0));
        yard.setBlock(0, 63, 0, Blocks.air, 0, 3);
        cake.onNeighborBlockChange(yard, 0, 64, 0, Blocks.stone);
        assertSame(Blocks.air, yard.getBlock(0, 64, 0));
    }

    @Test
    void theLowerHalfOfADoorDropsTheDoor() {
        var wood = new OwnKinds1710.Door(Material.wood);
        assertSame(Items.wooden_door, wood.getItemDropped(0, yard.rand, 0));
        assertNull(wood.getItemDropped(8, yard.rand, 0));
        assertSame(Items.iron_door, new OwnKinds1710.Door(Material.iron).getItemDropped(0, yard.rand, 0));
    }

    @Test
    void aTallPlantIsTwoBlocks() throws ReflectiveOperationException {
        var plant = new OwnKinds1710.TallPlant();
        yard.setBlock(0, 63, 0, Blocks.grass, 0, 3);
        yard.setBlock(0, 64, 0, Blocks.air, 0, 3);
        assertFalse(plant.canPlaceBlockAt(yard, 0, 64, 0), "stone above");
        yard.setBlock(0, 65, 0, Blocks.air, 0, 3);
        assertTrue(plant.canPlaceBlockAt(yard, 0, 64, 0));
        yard.setBlock(0, 64, 0, plant, 5, 3);
        assertFalse(plant.canBlockStay(yard, 0, 64, 0), "no upper half");
        yard.setBlock(0, 65, 0, plant, 8, 2);
        assertTrue(plant.canBlockStay(yard, 0, 64, 0));
        assertTrue(plant.canBlockStay(yard, 0, 65, 0));
        yard.setBlock(0, 63, 0, Blocks.stone, 0, 3);
        plant.updateTick(yard, 0, 64, 0, yard.rand);
        assertEquals(1, OwnKinds1710.DROPS.size());
        assertEquals(5, plant.damageDropped(5));
        assertEquals(0, plant.damageDropped(9));
        assertSame(Blocks.air, yard.getBlock(0, 64, 0));
        assertSame(Blocks.air, yard.getBlock(0, 65, 0));
    }

    @Test
    void shearsMakeTwoSmallOnesOfATallGrass() throws ReflectiveOperationException {
        var player = Broken1710.Sleeper.make(false);
        player.held = new ItemStack(Items.shears);
        new OwnKinds1710.TallPlant().harvestBlock(yard, player, 0, 64, 0, 3);
        assertEquals(1, OwnKinds1710.DROPS.size());
        assertSame(Item.getItemFromBlock((Block) Blocks.tallgrass), OwnKinds1710.DROPS.get(0).getItem());
        assertEquals(2, OwnKinds1710.DROPS.get(0).mcc$count());
    }

    @Test
    void aPotionIsDrunk() throws ReflectiveOperationException {
        var potion = new OwnKinds1710.Potion();
        var guest = OwnKinds1710.Guest.make();
        var stack = new ItemStack(Items.stick, 1);
        assertEquals(1, potion.getItemStackLimit(stack));
        assertEquals(32, potion.getMaxItemUseDuration(stack));
        assertSame(EnumAction.drink, potion.getItemUseAction(stack));
        assertTrue(potion.hasEffect(stack));
        assertSame(stack, potion.onItemRightClick(stack, yard, guest));
        assertSame(stack, guest.used);
        assertEquals(32, guest.useTicks);
        assertSame(Items.glass_bottle, potion.onEaten(stack, yard, guest).getItem());
        assertEquals(1, guest.effects.size());
        assertEquals(1, guest.effects.get(0).getPotionID());
        assertEquals(200, guest.effects.get(0).getDuration());
    }

    @Test
    void aPotionTellsItsEffect() {
        var potion = new OwnKinds1710.Potion();
        var stack = new ItemStack(Items.iron_sword, 1, 2); // 2: speed among the brewing values; any item that keeps a damage
        assertEquals("Potion of Swiftness", potion.getItemStackDisplayName(stack));
        var lines = new java.util.ArrayList<String>();
        potion.addInformation(stack, null, lines, false);
        assertTrue(lines.get(0).startsWith("\u00a77Speed ("), lines.toString());
        assertTrue(lines.contains("\u00a79+20% Speed"), lines.toString());
    }

    @Test
    void aFireEatsWhatBurnsAndGoesOutWithoutFuel() {
        var hearth = new OwnKinds1710.Hearth();
        var fire = new OwnKinds1710.Fire();
        var tinder = new OwnKinds1710.Tinder();
        hearth.setBlock(0, 64, 0, fire, 0, 3);
        hearth.setBlock(1, 64, 0, tinder, 0, 3);
        hearth.setBlock(1, 65, 0, Blocks.air, 0, 3);
        fire.updateTick(hearth, 0, 64, 0, new OwnKinds1710.Dice(0));
        assertSame(fire, hearth.getBlock(1, 64, 0), "the tinder caught fire");
        assertSame(fire, hearth.getBlock(0, 64, 0));
        assertEquals(List.of(30), hearth.delays);

        var bare = new OwnKinds1710.Hearth();
        bare.setBlock(0, 64, 0, fire, 3, 3);
        fire.updateTick(bare, 0, 64, 0, new OwnKinds1710.Dice(0));
        assertSame(fire, bare.getBlock(0, 64, 0), "young fire on stone stays");
        bare.setBlock(0, 64, 0, fire, 4, 3);
        fire.updateTick(bare, 0, 64, 0, new OwnKinds1710.Dice(0));
        assertSame(Blocks.air, bare.getBlock(0, 64, 0));
    }

    @Test
    void aFireJumpsAndRainPutsItOut() {
        var hearth = new OwnKinds1710.Hearth();
        var fire = new OwnKinds1710.Fire();
        var tinder = new OwnKinds1710.Tinder();
        hearth.setBlock(0, 64, 0, fire, 0, 3);
        hearth.setBlock(-1, 64, 0, tinder, 0, 3);
        hearth.setBlock(1, 67, 1, Blocks.air, 0, 3);
        hearth.setBlock(1, 67, 2, tinder, 0, 3);
        fire.updateTick(hearth, 0, 64, 0, new OwnKinds1710.Dice(0));
        assertSame(fire, hearth.getBlock(1, 67, 1), "three blocks up beside fuel");
        hearth.rain = true;
        fire.updateTick(hearth, 0, 64, 0, new OwnKinds1710.Dice(0));
        assertSame(Blocks.air, hearth.getBlock(0, 64, 0));
    }

    @Test
    void aPotDropsItsPlantAndWaitsForIt() throws ReflectiveOperationException {
        var room = room();
        var pot = new OwnKinds1710.Pot();
        room.blocks.put(List.of(0, 64, 0), pot);
        room.tiles.put(List.of(0, 64, 0), new legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityFlowerPot(Item.getItemFromBlock(Blocks.cactus), 0));
        var drops = pot.getDrops(room, 0, 64, 0, 0, 0);
        assertEquals(1, count(drops, Items.flower_pot));
        assertEquals(1, count(drops, Item.getItemFromBlock(Blocks.cactus)));
        assertTrue(pot.removedByPlayer(room, null, 0, 64, 0, true));
        assertSame(pot, room.getBlock(0, 64, 0));
        assertSame(Item.getItemFromBlock(Blocks.cactus), pot.getItem(room, 0, 64, 0));
    }

    @Test
    void tallGrassDropsASeedNowAndThen() {
        var grass = new OwnKinds1710.Grass();
        yard.rand = new OwnKinds1710.Dice(1);
        assertEquals(List.of(), grass.getDrops(yard, 0, 64, 0, 1, 0));
        yard.rand = new OwnKinds1710.Dice(0);
        assertEquals(1, count(grass.getDrops(yard, 0, 64, 0, 1, 0), Items.wheat_seeds));
        assertTrue(grass.getMaterial().isReplaceable());
        assertEquals(0.8F, (float) grass.getBlockBoundsMaxY());
    }

    @Test
    void aWoodenSlabWithoutItsOwnItemDropsTheGames() {
        assertSame(Item.getItemFromBlock(Blocks.wooden_slab), new OwnKinds1710.Slab().getItemDropped(0, yard.rand, 0));
    }

    @Test
    void aPortalHasNoSeams() {
        var portal = new testmod1710.PlainKinds1710.Gate();
        yard.setBlock(0, 64, 0, portal, 1, 2);
        yard.setBlock(0, 65, 0, portal, 1, 2);
        assertFalse(portal.shouldSideBeRendered(yard, 0, 65, 0, 1), "between two blocks of it");
        assertTrue(portal.shouldSideBeRendered(yard, 0, 64, -1, 2), "its broad face");
        assertFalse(portal.shouldSideBeRendered(yard, -1, 64, 0, 0));
        assertNull(portal.getItem(yard, 0, 64, 0));
        assertTrue(portal.getTickRandomly());
    }

    @Test
    void anItemWithNamedKindsShowsItsSecondBlockAndFallsBackToTheFirstName() {
        var pictures = new OwnKinds1710.Pictured();
        var item = new legacyconnector.v1_7_10.net.minecraft.item.ItemMultiTexture(new OwnKinds1710.Pictured(), pictures, new String[] {"a", "b"});
        item.getIconFromDamage(1);
        assertEquals("2:1", pictures.asked);
        assertTrue(item.getUnlocalizedName(new ItemStack(item, 1, 1)).endsWith(".b"));
        assertTrue(item.getUnlocalizedName(new ItemStack(item, 1, 7)).endsWith(".a"));
    }

    /** 1.7.10's BlockCrops.dropBlockAsItemWithChance passed 0 on, and a broken block went through it. */
    @Test
    void fortuneIsNotForCropsThatAreBroken() {
        var asked = new java.util.ArrayList<Integer>();
        org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockCore.brokenDrops(new OwnKinds1710.AskedCrop(asked), yard, 0, 64, 0, 7, 1.0F, 3);
        org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockCore.brokenDrops(new OwnKinds1710.AskedStone(asked), yard, 0, 64, 0, 0, 1.0F, 3);
        assertEquals(java.util.List.of(0, 3), asked);
    }

    /** A block with a dropBlockAsItemWithChance of its own drops what that drops, with the tool's Fortune; an explosion passes its chance on. */
    @Test
    void aModsOwnWayOfDroppingIsAsked() {
        var ore = new OwnKinds1710.SecondDrop();
        var drops = org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockCore.brokenDrops(ore, yard, 0, 64, 0, 2, 0.25F, 3);
        assertEquals(java.util.List.of("2 0.25 3"), ore.asked);
        assertSame(legacyconnector.v1_7_10.net.minecraft.init.Items.stick, drops.get(drops.size() - 1).getItem());
    }

    @Test
    void anExplosionLeavesOneStackInItsSize() {
        yard.rand = new java.util.Random(5);
        int left = 0;
        for (int i = 0; i < 400; i++) {
            left += org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockCore.brokenDrops(new OwnKinds1710.AskedStone(new java.util.ArrayList<>()), yard, 0, 64, 0, 0, 0.25F, 0).size();
        }
        assertTrue(left > 60 && left < 140, "about 100 of 400: " + left);
    }

    @Test
    void boneMealOnTallGrassNeedsRoomAbove() {
        var grass = new OwnKinds1710.Grass();
        yard.setBlock(0, 63, 0, Blocks.grass, 0, 2);
        yard.setBlock(0, 64, 0, grass, 1, 2);
        yard.setBlock(0, 65, 0, Blocks.stone, 0, 2);
        assertFalse(Blocks.double_plant.canPlaceBlockAt(yard, 0, 64, 0));
        grass.fertilize(yard, new OwnKinds1710.Dice(0), 0, 64, 0);
        assertSame(grass, yard.getBlock(0, 64, 0));
        assertSame(Blocks.stone, yard.getBlock(0, 65, 0));
    }
}
