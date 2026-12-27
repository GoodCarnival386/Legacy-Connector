package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoor;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLog;
import legacyconnector.v1_12_2.net.minecraft.block.BlockQuartz;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRailBase;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSkull;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSnow;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStem;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySkull;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Shapes1122;
import testmod1122.Trodden1122;

/** What 1.12.2's block classes did for a mod's subclass that adds nothing: turning, hiding faces, drops. */
class Shapes1122Test {
    private static final BlockPos AT = new BlockPos(0, 64, 0);
    private final Trodden1122.Yard yard = new Trodden1122.Yard();

    @BeforeAll
    static void boot() {
        GameForTests.entities();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void aWrenchTurnsPillarsAndRailsThroughTheirStates() {
        var log = new Shapes1122.Log();
        yard.setBlockState(AT, log.getDefaultState().withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.X), 3);
        List<Object> seen = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            assertTrue(log.rotateBlock(yard, AT, EnumFacing.UP));
            seen.add(yard.getBlockState(AT).getValue(BlockLog.LOG_AXIS));
        }
        assertEquals(List.of(BlockLog.EnumAxis.Y, BlockLog.EnumAxis.Z, BlockLog.EnumAxis.NONE, BlockLog.EnumAxis.X), seen);
        var rail = new Shapes1122.Rail();
        yard.setBlockState(AT, rail.getDefaultState(), 3);
        assertTrue(rail.rotateBlock(yard, AT, EnumFacing.UP));
        assertEquals(BlockRailBase.EnumRailDirection.EAST_WEST, yard.getBlockState(AT).getValue(rail.getShapeProperty()));
        var quartz = new Shapes1122.Quartz();
        yard.setBlockState(AT, quartz.getDefaultState(), 3);
        assertFalse(quartz.rotateBlock(yard, AT, EnumFacing.UP), "plain quartz has no direction");
        yard.setBlockState(AT, quartz.getDefaultState().withProperty(BlockQuartz.VARIANT, BlockQuartz.EnumType.LINES_Z), 3);
        assertTrue(quartz.rotateBlock(yard, AT, EnumFacing.UP));
        assertEquals(BlockQuartz.EnumType.LINES_X, yard.getBlockState(AT).getValue(BlockQuartz.VARIANT));
    }

    @Test
    void snowLiesOnlyOnWhatCarriesIt() {
        var snow = new Shapes1122.Snow();
        yard.setBlockState(AT.down(), Blocks.PACKED_ICE.getDefaultState(), 3);
        assertFalse(snow.canPlaceBlockAt(yard, AT));
        yard.setBlockState(AT.down(), snow.getDefaultState().withProperty(BlockSnow.LAYERS, 7), 3);
        assertFalse(snow.canPlaceBlockAt(yard, AT));
        yard.setBlockState(AT.down(), snow.getDefaultState().withProperty(BlockSnow.LAYERS, 8), 3);
        assertTrue(snow.canPlaceBlockAt(yard, AT));
        var three = snow.getDefaultState().withProperty(BlockSnow.LAYERS, 3);
        yard.setBlockState(AT, three, 3);
        snow.neighborChanged(three, yard, AT, Blocks.STONE, AT.down());
        assertEquals(three, yard.getBlockState(AT));
        yard.setBlockState(AT.down(), Blocks.AIR.getDefaultState(), 3);
        snow.neighborChanged(three, yard, AT, Blocks.STONE, AT.down());
        assertEquals(Blocks.AIR, yard.getBlockState(AT).getBlock());
        assertEquals(4, snow.quantityDropped(three, 0, new Random(1)));
        yard.setBlockState(AT.east(), snow.getDefaultState().withProperty(BlockSnow.LAYERS, 3), 3);
        assertFalse(snow.shouldSideBeRendered(three, yard, AT, EnumFacing.EAST));
        yard.setBlockState(AT.east(), snow.getDefaultState().withProperty(BlockSnow.LAYERS, 2), 3);
        assertTrue(snow.shouldSideBeRendered(three, yard, AT, EnumFacing.EAST));
    }

    @Test
    void glassHidesTheFacesBetweenItself() {
        var glass = new Shapes1122.Glass(false);
        var leaves = new Shapes1122.Glass(true);
        var pane = new Shapes1122.Pane();
        yard.setBlockState(AT.east(), glass.getDefaultState(), 3);
        assertFalse(glass.shouldSideBeRendered(glass.getDefaultState(), yard, AT, EnumFacing.EAST));
        yard.setBlockState(AT.east(), leaves.getDefaultState(), 3);
        assertTrue(leaves.shouldSideBeRendered(leaves.getDefaultState(), yard, AT, EnumFacing.EAST));
        yard.setBlockState(AT.east(), pane.getDefaultState(), 3);
        assertFalse(pane.shouldSideBeRendered(pane.getDefaultState(), yard, AT, EnumFacing.EAST));
        assertTrue(pane.silk());
    }

    @Test
    void shearsTakeTheWebAndTheBush() throws ReflectiveOperationException {
        var who = Shapes1122.Fighter.make("Ann");
        var web = new Shapes1122.Web();
        Block.mcc$captureSpawns(() -> web.harvestBlock(yard, who, AT, web.getDefaultState(), null, new ItemStack(Items.SHEARS)));
        assertEquals(1, who.stats);
        var bush = new Shapes1122.Bush();
        var drops = Block.mcc$captureSpawns(() -> bush.harvestBlock(yard, who, AT, bush.getDefaultState(), null, new ItemStack(Items.SHEARS)));
        assertEquals(1, drops.size());
        assertEquals(new ItemStack(Blocks.DEADBUSH).getItem(), drops.get(0).getItem());
    }

    @Test
    void aHeadDropsWhoseItIs() {
        var block = new Shapes1122.Skull();
        var skull = new TileEntitySkull();
        var owner = new com.mojang.authlib.GameProfile(new UUID(1, 2), "Ann");
        skull.setPlayerProfile(owner);
        yard.tiles.put(AT, skull);
        var drops = block.getDrops(yard, AT, block.getDefaultState(), 0);
        assertEquals(1, drops.size());
        assertEquals(3, drops.get(0).getMetadata());
        assertEquals("Ann", drops.get(0).getTagCompound().getCompoundTag("SkullOwner").getString("Name"));
        assertEquals(List.of(), block.getDrops(yard, AT, block.getDefaultState().withProperty(BlockSkull.NODROP, true), 0));
        skull.setType(1);
        assertEquals(1, block.getDrops(yard, AT, block.getDefaultState(), 0).get(0).getMetadata());
    }

    @Test
    void doorsAndStems() {
        var door = new Shapes1122.Door();
        assertEquals(Items.OAK_DOOR, door.getItem(yard, AT, door.getDefaultState()).getItem());
        assertEquals(Items.OAK_DOOR, door.getItemDropped(door.getDefaultState().withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.LOWER), new Random(1), 0));
        assertEquals(Items.AIR, door.getItemDropped(door.getDefaultState().withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.UPPER), new Random(1), 0));
        door.setTranslationKey("gate");
        assertEquals("item.gate.name", door.getLocalizedName());
        var stem = new Shapes1122.Stem();
        assertEquals(0.5D, stem.getBoundingBox(stem.getDefaultState().withProperty(BlockStem.AGE, 3), yard, AT).maxY);
    }
}
