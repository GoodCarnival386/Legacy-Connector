package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.NoSuchElementException;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoor;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRailBase;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRailPowered;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemMap;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapedRecipes;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapelessRecipes;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionHelper;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityEndGateway;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityStructure;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.HttpUtil;
import legacyconnector.v1_12_2.net.minecraft.util.MapPopulator;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import legacyconnector.v1_12_2.net.minecraft.village.VillageCollection;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Commons1122;

/** Methods 1.12.2's own classes have and mods' subclasses and callers rest on, each as the original has it. */
class Commons1122Test {
    private static final BlockPos AT = new BlockPos(0, 64, 0);
    private final Commons1122.Yard yard = new Commons1122.Yard();

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aModsPoweredRailPassesTheSignalEightRailsOn() {
        var rail = new Commons1122.Rail();
        var on = rail.getDefaultState().withProperty(BlockRailPowered.SHAPE, BlockRailBase.EnumRailDirection.NORTH_SOUTH).withProperty(BlockRailPowered.POWERED, true);
        for (int i = 0; i <= 9; ++i) yard.states.put(AT.south(i), on);
        yard.powered.add(AT.south(8));
        assertTrue(rail.signal(yard, AT, true));
        assertFalse(rail.signal(yard, AT, false));
        yard.powered.clear();
        yard.powered.add(AT.south(9));
        assertFalse(rail.signal(yard, AT, true));

        // the first rail goes on when it is told, and off again when the line is cut
        yard.powered.add(AT.south(3));
        yard.states.put(AT, on.withProperty(BlockRailPowered.POWERED, false));
        rail.told(yard, AT);
        assertTrue(yard.getBlockState(AT).getValue(BlockRailPowered.POWERED));
        yard.states.put(AT.south(2), on.withProperty(BlockRailPowered.POWERED, false));
        rail.told(yard, AT);
        assertFalse(yard.getBlockState(AT).getValue(BlockRailPowered.POWERED));
    }

    @Test
    void aModsChorusPlantFallsWithoutGround() {
        var plant = new Commons1122.Plant();
        yard.states.put(AT, plant.getDefaultState());
        yard.states.put(AT.down(), Blocks.END_STONE.getDefaultState());
        plant.neighborChanged(yard.getBlockState(AT), yard, AT, plant, AT.down());
        assertTrue(yard.done.isEmpty());

        yard.states.remove(AT.down());
        assertFalse(plant.canSurviveAt(yard, AT));
        plant.neighborChanged(yard.getBlockState(AT), yard, AT, plant, AT.down());
        plant.tick(yard, AT);
        assertEquals(List.of("again in 1", "destroyed true"), yard.done);

        // a branch holds on to a plant beside it that stands on something
        yard.states.put(AT, plant.getDefaultState());
        yard.states.put(AT.east(), plant.getDefaultState());
        yard.states.put(AT.east().down(), Blocks.END_STONE.getDefaultState());
        assertTrue(plant.canSurviveAt(yard, AT));
        yard.states.put(AT.up(), Blocks.STONE.getDefaultState());
        yard.states.put(AT.down(), Blocks.STONE.getDefaultState());
        assertFalse(plant.canSurviveAt(yard, AT));
    }

    @Test
    void aSkullFindsTheWitherItWouldFinish() {
        var skull = new Commons1122.Skull();
        var sand = Blocks.SOUL_SAND.getDefaultState();
        assertFalse(skull.fits(yard, AT));
        for (BlockPos pos : List.of(AT.down(), AT.down().east(), AT.down().west(), AT.down(2))) yard.states.put(pos, sand);
        assertTrue(skull.fits(yard, AT));
        yard.states.put(AT.down(2).east(), sand);
        assertFalse(skull.fits(yard, AT));
    }

    @Test
    void aModsGatewaySendsWhatIsInItAndRests() throws ReflectiveOperationException {
        var gateway = new TileEntityEndGateway();
        gateway.setWorld(yard);
        gateway.setPos(AT);
        gateway.setExactPosition(new BlockPos(100, 50, -100));
        var traveller = Allocated.of(Commons1122.Traveller.class);
        yard.entities.add(traveller);
        assertTrue(gateway.isSpawning());
        gateway.update();
        assertArrayEquals(new double[] {100.5, 50.5, -99.5}, traveller.sent);
        assertTrue(gateway.isCoolingDown());
        assertEquals(List.of("event 1"), yard.done);

        traveller.sent = null;
        for (int i = 0; i < 40; ++i) gateway.update();
        assertNull(traveller.sent);
        gateway.update();
        assertNotNull(traveller.sent);

        var saved = gateway.writeToNBT(new NBTTagCompound());
        assertEquals(42, saved.getLong("Age"));
        var read = new TileEntityEndGateway();
        read.readFromNBT(saved);
        assertEquals(42 / 200F, read.getSpawnPercent(0));
        assertTrue(read.writeToNBT(new NBTTagCompound()).getBoolean("ExactTeleport"));
    }

    private TileEntityStructure structure(BlockPos pos, TileEntityStructure.Mode mode) {
        var tile = new TileEntityStructure();
        tile.setWorld(yard);
        tile.setPos(pos);
        tile.setName("house");
        tile.setMode(mode);
        yard.states.put(pos, Blocks.STRUCTURE_BLOCK.getDefaultState());
        yard.tiles.put(pos, tile);
        return tile;
    }

    @Test
    void aStructureBlockMeasuresBetweenItsCorners() {
        var save = structure(AT, TileEntityStructure.Mode.SAVE);
        assertFalse(save.detectSize());
        structure(new BlockPos(2, 60, 2), TileEntityStructure.Mode.CORNER);
        structure(new BlockPos(8, 70, 9), TileEntityStructure.Mode.CORNER);
        assertTrue(save.detectSize());
        assertEquals(new BlockPos(3, -3, 3), save.getPosition());
        assertEquals(new BlockPos(5, 9, 6), save.getStructureSize());
        save.nextMode();
        assertSame(TileEntityStructure.Mode.LOAD, save.getMode());
        assertFalse(save.detectSize());
    }

    @Test
    void aModsVillagerMakesAVillageOfTheDoorsAroundIt() {
        var door = Blocks.OAK_DOOR.getDefaultState().withProperty(BlockDoor.FACING, EnumFacing.NORTH);
        yard.states.put(AT, door.withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.LOWER));
        yard.states.put(AT.up(), door.withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.UPPER));
        yard.roofFrom = 1;
        var villages = new VillageCollection("villages");
        villages.setWorldsForAll(yard);
        villages.tick();
        assertNull(villages.getNearestVillage(AT, 32));
        villages.addToVillagerPositionList(AT.east(3));
        villages.tick();
        var village = villages.getNearestVillage(AT.east(40), 32);
        assertNotNull(village);
        assertEquals(1, village.getNumVillageDoors());
        assertEquals(AT, village.getCenter());
        assertEquals(32, village.getVillageRadius());
        var info = village.getNearestDoor(AT);
        assertSame(EnumFacing.SOUTH, info.getInsideDirection());
        assertSame(info, village.getDoorInfo(AT));
        yard.states.put(AT.south(), Blocks.STONE.getDefaultState());
        assertNull(village.getDoorInfo(AT));

        var again = new VillageCollection("villages");
        again.readFromNBT(villages.writeToNBT(new NBTTagCompound()));
        again.setWorldsForAll(yard);
        assertEquals(1, again.getNearestVillage(AT, 0).getNumVillageDoors());

        yard.states.clear();
        villages.tick();
        assertTrue(info.getIsDetachedFromVillageFlag());
        assertNull(villages.getNearestVillage(AT, 32));
    }

    @Test
    void gunpowderChangesTheBottleNotThePotion() {
        assertFalse(PotionHelper.isTypeConversionReagent(new ItemStack(Items.GUNPOWDER)));
        assertTrue(PotionHelper.isReagent(new ItemStack(Items.GUNPOWDER)));
        assertTrue(PotionHelper.hasConversions(new ItemStack(Items.POTIONITEM), new ItemStack(Items.GUNPOWDER)));
        assertFalse(PotionHelper.hasConversions(new ItemStack(Items.STICK), new ItemStack(Items.GUNPOWDER)));
        assertSame(Items.SPLASH_POTION, PotionHelper.doReaction(new ItemStack(Items.GUNPOWDER), new ItemStack(Items.POTIONITEM)).getItem());
    }

    private static com.google.gson.JsonObject json(String text) {
        return com.google.gson.JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
    }

    @Test
    void recipesAreReadFromJson() {
        var shaped = ShapedRecipes.deserialize(json("{'pattern':['   ',' # ',' # '],'key':{'#':{'item':'minecraft:stick'}},'result':{'item':'minecraft:apple','count':2}}"));
        assertEquals(1, shaped.recipeWidth);
        assertEquals(2, shaped.recipeHeight);
        assertEquals(2, shaped.getRecipeOutput().getCount());
        var shapeless = ShapelessRecipes.deserialize(json("{'ingredients':[{'item':'minecraft:stick'},{'item':'minecraft:apple'}],'result':{'item':'minecraft:apple'}}"));
        assertEquals(2, shapeless.getIngredients().size());
        assertThrows(com.google.gson.JsonParseException.class, () -> ShapelessRecipes.deserialize(json("{'ingredients':[],'result':{'item':'minecraft:apple'}}")));
    }

    @Test
    void smallHelpers() {
        assertEquals("{a=1, b=2}", MapPopulator.createMap(List.of("a", "b"), List.of(1, 2)).toString());
        assertThrows(NoSuchElementException.class, () -> MapPopulator.createMap(List.of("a", "b"), List.of(1)));
        assertThrows(NoSuchElementException.class, () -> MapPopulator.createMap(List.of("a"), List.of(1, 2)));
        assertEquals(17, TextFormatting.getValidValues(true, false).size()); // the colours and reset
        assertEquals(-12173266, ItemMap.getColor(new ItemStack(Items.FILLED_MAP)));
        var data = new LinkedHashMap<String, Object>();
        data.put("a b", "c&d");
        data.put("n", null);
        assertEquals("a+b=c%26d&n", HttpUtil.buildPostString(data));
    }
}
