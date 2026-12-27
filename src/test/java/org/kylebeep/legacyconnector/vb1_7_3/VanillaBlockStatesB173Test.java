package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VanillaBlockStatesB173Test {
    @BeforeAll static void bootstrap()throws Exception {
        var dist=net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");dist.setAccessible(true);dist.set(null,net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();
    }
    @Test void betaStairsUseAllFourClassicDirectionsAndOnlyBottomHalves(){
        Direction[] facings={Direction.EAST,Direction.WEST,Direction.SOUTH,Direction.NORTH};
        for(int id:new int[]{53,67}){
            var block=id==53?Blocks.OAK_STAIRS:Blocks.COBBLESTONE_STAIRS;
            for(int meta=0;meta<4;meta++){
                var state=VanillaBlockStatesB173.modernState(id,meta,block.defaultBlockState().setValue(StairBlock.HALF,Half.TOP));
                assertNotNull(state);assertSame(block,state.getBlock());
                assertEquals(facings[meta],state.getValue(StairBlock.FACING));
                assertEquals(Half.BOTTOM,state.getValue(StairBlock.HALF));
                assertEquals(meta,VanillaBlockStatesB173.legacyMeta(state).intValue());
                assertEquals(Half.BOTTOM,VanillaBlockStatesB173.modernState(id,meta|4,block.defaultBlockState()).getValue(StairBlock.HALF));
            }
        }
    }
    @Test void bothBetaDoorHalvesCarryFacingAndOpenBitsWithoutLaterHingeMetadata(){
        Direction[] facings={Direction.EAST,Direction.SOUTH,Direction.WEST,Direction.NORTH};
        for(int id:new int[]{64,71}){
            var block=id==64?Blocks.OAK_DOOR:Blocks.IRON_DOOR;
            var base=block.defaultBlockState().setValue(DoorBlock.HINGE,DoorHingeSide.RIGHT).setValue(DoorBlock.POWERED,true);
            for(int meta=0;meta<16;meta++){
                var state=VanillaBlockStatesB173.modernState(id,meta,base);
                assertNotNull(state);assertSame(block,state.getBlock());
                assertEquals(facings[meta&3],state.getValue(DoorBlock.FACING));
                assertEquals((meta&8)==0?DoubleBlockHalf.LOWER:DoubleBlockHalf.UPPER,state.getValue(DoorBlock.HALF));
                assertEquals((meta&4)!=0,state.getValue(DoorBlock.OPEN));
                assertEquals(DoorHingeSide.RIGHT,state.getValue(DoorBlock.HINGE));assertTrue(state.getValue(DoorBlock.POWERED));
                assertEquals(meta,VanillaBlockStatesB173.legacyMeta(state).intValue());
            }
            assertEquals(DoorHingeSide.RIGHT,base.getValue(DoorBlock.HINGE));assertTrue(base.getValue(DoorBlock.POWERED));
        }
    }
    @Test void theMetadataOfDustIsItsPower(){
        for(int meta=0;meta<16;meta++)assertEquals(meta,VanillaBlockStatesB173.legacyMeta(VanillaBlockStatesB173.modernState(55,meta,Blocks.REDSTONE_WIRE.defaultBlockState())));
    }
    @Test void railsHaveBetasShapesAndTheStateOfAStraightRailInBitEight(){
        for(int meta=0;meta<10;meta++)assertEquals(meta,VanillaBlockStatesB173.legacyMeta(VanillaBlockStatesB173.modernState(66,meta,Blocks.RAIL.defaultBlockState())));
        assertEquals(net.minecraft.world.level.block.state.properties.RailShape.SOUTH_EAST,
                VanillaBlockStatesB173.modernState(66,6,Blocks.RAIL.defaultBlockState()).getValue(net.minecraft.world.level.block.RailBlock.SHAPE));
        for(int id:new int[]{27,28})for(int meta:new int[]{0,1,2,3,4,5,8,9,10,11,12,13}){
            var block=id==27?Blocks.POWERED_RAIL:Blocks.DETECTOR_RAIL;
            assertEquals(meta,VanillaBlockStatesB173.legacyMeta(VanillaBlockStatesB173.modernState(id,meta,block.defaultBlockState())),id+":"+meta);
        }
    }
    @Test void whatFacesThePlacerKeepsItsMetadata(){
        java.util.Map<Integer,net.minecraft.world.level.block.Block> blocks=java.util.Map.of(86,Blocks.CARVED_PUMPKIN,91,Blocks.JACK_O_LANTERN,93,Blocks.REPEATER,96,Blocks.OAK_TRAPDOOR);
        blocks.forEach((id,block)->{
            for(int meta=0;meta<(id==93?16:id==96?8:4);meta++)
                assertEquals(meta,VanillaBlockStatesB173.legacyMeta(VanillaBlockStatesB173.modernState(id,meta,block.defaultBlockState())),id+":"+meta);
        });
        for(int meta=2;meta<6;meta++)assertEquals(meta,VanillaBlockStatesB173.legacyMeta(VanillaBlockStatesB173.modernState(61,meta,Blocks.FURNACE.defaultBlockState())));
        assertEquals(Direction.SOUTH,VanillaBlockStatesB173.modernState(86,0,Blocks.CARVED_PUMPKIN.defaultBlockState()).getValue(net.minecraft.world.level.block.CarvedPumpkinBlock.FACING));
        assertTrue(VanillaBlockStatesB173.modernState(61,4,Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.FurnaceBlock.LIT,true)).getValue(net.minecraft.world.level.block.FurnaceBlock.LIT));
    }
    @Test void unsupportedBlocksAndWrongBaseTypesRemainOutsideTheMapping(){
        assertNull(VanillaBlockStatesB173.modernState(1,7,Blocks.STONE.defaultBlockState()));
        assertNull(VanillaBlockStatesB173.legacyMeta(Blocks.STONE.defaultBlockState()));
        assertNull(VanillaBlockStatesB173.modernState(53,0,Blocks.BIRCH_STAIRS.defaultBlockState()));
        assertNull(VanillaBlockStatesB173.legacyMeta(Blocks.BIRCH_STAIRS.defaultBlockState()));
        assertNull(VanillaBlockStatesB173.modernState(64,0,Blocks.BIRCH_DOOR.defaultBlockState()));
        assertNull(VanillaBlockStatesB173.legacyMeta(Blocks.BIRCH_DOOR.defaultBlockState()));
        assertNull(VanillaBlockStatesB173.modernState(67,0,Blocks.OAK_STAIRS.defaultBlockState()));
        assertNull(VanillaBlockStatesB173.modernState(71,0,Blocks.OAK_DOOR.defaultBlockState()));
    }
}
