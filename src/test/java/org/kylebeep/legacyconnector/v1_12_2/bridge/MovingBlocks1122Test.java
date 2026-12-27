package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.BlockPistonBase;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityPiston;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.client.MovingPistonDraw;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;
import testmod1122.Pushers1122;

/** Pistons of a 1.12.2 mod and the moving block, as BlockPistonBase, BlockPistonMoving and TileEntityPiston have them. */
class MovingBlocks1122Test {
    private static final BlockPos AT = new BlockPos(0, 64, 0), FRONT = AT.offset(EnumFacing.EAST), FAR = FRONT.offset(EnumFacing.EAST);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static IBlockState facingEast(Pushers1122.Piston piston, boolean extended) {
        return piston.getDefaultState().withProperty(BlockPistonBase.FACING, EnumFacing.EAST).withProperty(BlockPistonBase.EXTENDED, extended);
    }

    private static TileEntityPiston moving(Pushers1122.Yard yard, BlockPos at) {
        assertSame(Blocks.PISTON_EXTENSION, yard.getBlockState(at).getBlock());
        return assertInstanceOf(TileEntityPiston.class, yard.getTileEntity(at));
    }

    @Test
    void aSignalSendsTheBlockOnItsWay() {
        var yard = new Pushers1122.Yard();
        var piston = new Pushers1122.Piston(false);
        yard.states.put(AT, facingEast(piston, false));
        yard.states.put(FRONT, Blocks.STONE.getDefaultState());
        yard.powered = true;
        piston.neighborChanged(yard.getBlockState(AT), yard, AT, Blocks.STONE, FRONT);
        assertEquals(List.of("0 5"), yard.events);
        assertSame(Blocks.STONE, yard.getBlockState(FRONT).getBlock(), "nothing moves before the event");

        assertTrue(piston.eventReceived(yard.getBlockState(AT), yard, AT, 0, 5));
        assertTrue(yard.getBlockState(AT).getValue(BlockPistonBase.EXTENDED));
        var stone = moving(yard, FAR);
        assertSame(Blocks.STONE, stone.getPistonState().getBlock());
        assertTrue(stone.isExtending());
        assertFalse(stone.shouldPistonHeadBeRendered());
        var head = moving(yard, FRONT);
        assertSame(Blocks.PISTON_HEAD, head.getPistonState().getBlock());
        assertTrue(head.shouldPistonHeadBeRendered());

        yard.events.clear();
        for (int i = 0; i < 3; i++) stone.update();
        assertSame(Blocks.STONE, yard.getBlockState(FAR).getBlock());
        assertEquals(List.of("landed"), yard.events);
    }

    @Test
    void withoutASignalTheStickyOnePullsBack() {
        var yard = new Pushers1122.Yard();
        var piston = new Pushers1122.Piston(true);
        yard.states.put(AT, facingEast(piston, true));
        yard.states.put(FRONT, Blocks.PISTON_HEAD.getDefaultState());
        yard.states.put(FAR, Blocks.STONE.getDefaultState());
        piston.neighborChanged(yard.getBlockState(AT), yard, AT, Blocks.STONE, FRONT);
        assertEquals(List.of("1 5"), yard.events);
        assertTrue(piston.eventReceived(yard.getBlockState(AT), yard, AT, 1, 5));
        var base = moving(yard, AT);
        assertSame(piston, base.getPistonState().getBlock());
        assertFalse(base.isExtending());
        assertTrue(base.shouldPistonHeadBeRendered());
        assertSame(Blocks.STONE, moving(yard, FRONT).getPistonState().getBlock());
        assertSame(Blocks.AIR, yard.getBlockState(FAR).getBlock());
    }

    @Test
    void theBoxesFollowTheBlock() {
        var yard = new Pushers1122.Yard();
        var tile = new TileEntityPiston(Blocks.STONE.getDefaultState(), EnumFacing.EAST, true, false);
        yard.states.put(AT, Blocks.PISTON_EXTENSION.getDefaultState());
        yard.setTileEntity(AT, tile);
        assertEquals(new AxisAlignedBB(-1, 0, 0, 0, 1, 1), tile.getAABB(yard, AT));
        tile.update();
        assertEquals(new AxisAlignedBB(-1, 0, 0, 0.5, 1, 1), Blocks.PISTON_EXTENSION.getBoundingBox(yard.getBlockState(AT), yard, AT));
        List<AxisAlignedBB> boxes = new ArrayList<>();
        Blocks.PISTON_EXTENSION.addCollisionBoxToList(yard.getBlockState(AT), yard, AT, new AxisAlignedBB(AT).grow(2), boxes, null, false);
        assertEquals(List.of(new AxisAlignedBB(-0.5, 64, 0, 0.5, 65, 1)), boxes);
    }

    @Test
    void whatIsInTheWayGoesAlong() throws ReflectiveOperationException {
        var yard = new Pushers1122.Yard();
        var crate = Allocated.of(Pushers1122.Crate.class);
        crate.box = new AxisAlignedBB(0.2, 64, 0.2, 0.8, 64.6, 0.8);
        yard.entities.add(crate);
        var tile = new TileEntityPiston(Blocks.STONE.getDefaultState(), EnumFacing.EAST, true, false);
        yard.states.put(AT, Blocks.PISTON_EXTENSION.getDefaultState());
        yard.setTileEntity(AT, tile);
        tile.update();
        assertEquals(0.5 + 0.01, crate.box.minX, 1e-9);
        tile.update();
        assertEquals(1.0 + 0.01, crate.box.minX, 1e-9);
    }

    @Test
    void itIsSavedWithTheBlockItCarries() {
        var tile = new TileEntityPiston(Blocks.STONE.getDefaultState(), EnumFacing.UP, false, false);
        var tag = tile.writeToNBT(new NBTTagCompound());
        assertEquals(1, tag.getInteger("blockId"));
        var read = new TileEntityPiston();
        read.readFromNBT(tag);
        assertSame(Blocks.STONE, read.getPistonState().getBlock());
        assertEquals(EnumFacing.UP, read.getFacing());
        assertFalse(read.isExtending());
    }

    @Test
    void aTileEntitySetAtTheMovingBlockIsKept() throws ReflectiveOperationException {
        var at = new net.minecraft.core.BlockPos(0, 64, 0);
        var there = net.minecraft.world.level.block.Blocks.MOVING_PISTON.defaultBlockState();
        var game = LegacyMovingPiston1122.host(at, there, new TileEntityPiston(Blocks.STONE.getDefaultState(), EnumFacing.EAST, true, false), null);
        assertFalse(game instanceof LegacyMovingPiston1122);
        assertTrue(game.getMovedState().is(net.minecraft.world.level.block.Blocks.STONE));
        assertEquals(net.minecraft.core.Direction.EAST, game.getDirection());

        var slider = new Pushers1122.Slider(Blocks.STONE.getDefaultState(), EnumFacing.EAST);
        var own = assertInstanceOf(LegacyMovingPiston1122.class, LegacyMovingPiston1122.host(at, there, slider, null));
        assertSame(slider, own.legacy());
        assertSame(slider, TileViews1122.view(null, own));
        var level = BlocksLevel.of(Map.of(at, there));
        own.legacyTick(level);
        assertEquals(1, slider.ticks);
        slider.setWorld(WorldBridge1122.wrap(level));
        slider.setPos(AT);
        assertEquals(new net.minecraft.world.phys.AABB(-1, 0, 0, 0, 1, 1), own.getCollisionShape(level, at).bounds());
        own.setRemoved();
        assertTrue(slider.isInvalid());
    }

    /** 1.12.2 saved the tile entity with its chunk: a world left in the middle of a move goes on with the mod's own. */
    @Test
    void itComesBackWithTheChunk() throws ReflectiveOperationException {
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        TileEntityBridge1122.registerClass(Pushers1122.Slider.class, "testmod1122:slider");
        var at = new net.minecraft.core.BlockPos(0, 64, 0);
        var there = net.minecraft.world.level.block.Blocks.MOVING_PISTON.defaultBlockState();
        var slider = new Pushers1122.Slider(Blocks.STONE.getDefaultState(), EnumFacing.EAST);
        slider.setPos(AT);
        slider.ticks = 3;
        var tag = LegacyMovingPiston1122.host(at, there, slider, null).saveWithFullMetadata(registries);
        var back = assertInstanceOf(LegacyMovingPiston1122.class, org.kylebeep.legacyconnector.core.HostedMovingPiston.load(at, there, tag, registries));
        var read = assertInstanceOf(Pushers1122.Slider.class, back.legacy());
        assertEquals(3, read.ticks);
        assertSame(Blocks.STONE, read.getPistonState().getBlock());
        assertTrue(back.getMovedState().is(net.minecraft.world.level.block.Blocks.STONE));
        back.setLevel(BlocksLevel.of(Map.of(at, there)));
        assertTrue(read.hasWorld());
        // the game's own moving block has nothing of a mod's in it
        var game = LegacyMovingPiston1122.host(at, there, new TileEntityPiston(Blocks.STONE.getDefaultState(), EnumFacing.EAST, true, false), null);
        org.junit.jupiter.api.Assertions.assertNull(org.kylebeep.legacyconnector.core.HostedMovingPiston.load(at, there, game.saveWithFullMetadata(registries), registries));
    }

    /** The game's drawing reads properties a mod's piston has not, and threw. */
    @Test
    void aModsPistonTakesItsHeadBackInSight() {
        var piston = new Pushers1122.Piston(true);
        piston.setRegistryName(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("pushers", "sticky"));
        var modern = new Legacy1122PlainBlock(piston, net.minecraft.world.level.block.state.BlockBehaviour.Properties.of());
        piston.mcc$modern = modern;
        var moved = StatesBridge1122.toModern(facingEast(piston, false));
        assertTrue(MovingPistonDraw.isOldBase(moved));
        assertTrue(MovingPistonDraw.sticky(moved));
        assertTrue(StatesBridge1122.toLegacy(MovingPistonDraw.extended(moved)).getValue(BlockPistonBase.EXTENDED));
        assertFalse(MovingPistonDraw.isOldBase(net.minecraft.world.level.block.Blocks.PISTON.defaultBlockState()));
    }
}
