package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.NamedSign1122;

/** Single answers of 1.12.2's classes that mods build on. */
class SmallAnswers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void tileDispatcherDropsItsFrameButKeepsRendererRegistrations() throws Exception {
        var dispatcher = TileEntityRendererDispatcher.instance;
        var renderer = dispatcher.getRenderer(legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySign.class);
        dispatcher.world = Allocated.of(legacyconnector.v1_12_2.net.minecraft.client.multiplayer.WorldClient.class);
        dispatcher.entity = Allocated.of(legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem.class);
        var hit = TileEntityRendererDispatcher.class.getDeclaredField("mcc$local_cameraHitResult");
        hit.setAccessible(true);
        TileEntityRendererDispatcher.mcc$set$cameraHitResult(dispatcher,
                new RayTraceResult(new Vec3d(0, 0, 0), EnumFacing.UP, BlockPos.ORIGIN));
        org.kylebeep.legacyconnector.core.WorldStateReset.clientLoggedOut();
        assertNull(dispatcher.world);
        assertNull(dispatcher.entity);
        assertNull(hit.get(dispatcher));
        assertSame(renderer, dispatcher.getRenderer(legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySign.class));
    }

    @Test
    void theNameShowsOnlyUnderTheCrosshair() throws Exception {
        var dispatcher = Allocated.of(TileEntityRendererDispatcher.class);
        var renderer = new NamedSign1122.Renderer();
        renderer.setRendererDispatcher(dispatcher);
        var tile = new NamedSign1122.Tile();
        tile.setPos(new BlockPos(1, 64, 1));
        TileEntityRendererDispatcher.mcc$set$cameraHitResult(dispatcher, new RayTraceResult(new Vec3d(0, 0, 0), EnumFacing.UP, new BlockPos(2, 64, 1)));
        renderer.render(tile, 0, 0, 0, 0, -1, 1);
        assertTrue(renderer.log.isEmpty(), renderer.log.toString());
        TileEntityRendererDispatcher.mcc$set$cameraHitResult(dispatcher, new RayTraceResult(new Vec3d(0, 0, 0), EnumFacing.UP, new BlockPos(1, 64, 1)));
        renderer.render(tile, 0, 0, 0, 0, -1, 1);
        assertEquals(List.of("dark true", "Mine 12", "dark false"), renderer.log.stream().map(s -> s.replaceAll("\u00a7.", "")).toList());
    }

    @Test
    void theRenderDistanceWeightIsTheGames() {
        double before = Entity.getRenderDistanceWeight();
        try {
            Entity.setRenderDistanceWeight(2.5D);
            assertEquals(2.5D, Entity.getRenderDistanceWeight());
            assertEquals(2.5D, net.minecraft.world.entity.Entity.getViewScale());
        } finally {
            Entity.setRenderDistanceWeight(before);
        }
    }

    @Test
    void anItemDecidesWhetherItIsEnchanted() {
        var stack = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
        var wand = new ItemCallbacks1122(new testmod1122.OwnAnswers1122.Wand());
        assertTrue(wand.enchantable);
        assertEquals(true, wand.enchantable(stack));
        assertEquals(false, new ItemCallbacks1122(new legacyconnector.v1_12_2.net.minecraft.item.Item()).enchantable);
    }

    @Test
    void aBlockDecidesWhetherMobsWalkThroughIt() {
        assertEquals(net.minecraft.world.level.pathfinder.PathType.OPEN, walked(legacyconnector.v1_12_2.net.minecraft.block.material.Material.ROCK, 50));
        assertEquals(net.minecraft.world.level.pathfinder.PathType.BLOCKED, walked(legacyconnector.v1_12_2.net.minecraft.block.material.Material.ROCK, 5));
        org.junit.jupiter.api.Assertions.assertNull(walked(legacyconnector.v1_12_2.net.minecraft.block.material.Material.WATER, 5));
    }

    private static net.minecraft.world.level.pathfinder.PathType walked(legacyconnector.v1_12_2.net.minecraft.block.material.Material material, int y) {
        var block = new testmod1122.OwnAnswers1122.Curtain(material);
        var world = (legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess) java.lang.reflect.Proxy.newProxyInstance(SmallAnswers1122Test.class.getClassLoader(),
                new Class<?>[] {legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess.class}, (proxy, method, args) -> method.getName().equals("getBlockState") ? block.getDefaultState() : null);
        return Legacy1122BlockCore.walkable(block, world, new BlockPos(0, y, 0));
    }
}
