package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.ViewFrustum;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.IRenderChunkFactory;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.RenderChunk;
import legacyconnector.v1_12_2.net.minecraft.realms.RealmsBridge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;

/** What members of 1.12.2 do that the shim lacked. */
class PlaceholderBehaviour1122Test {
    @BeforeAll
    static void boot(@TempDir Path dir) {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(dir);
        GameForTests.boot();
    }

    /** A mod's own grid for a second view, as 1.12.2 filled it. */
    private static final class OwnGrid extends ViewFrustum {
        OwnGrid(int distance) {
            super(null, distance, null, null);
        }

        @Override
        public void createRenderChunks(IRenderChunkFactory factory) {
            RenderChunk[] chunks = new RenderChunk[countChunksX * countChunksY * countChunksZ];
            for (int i = 0; i < chunks.length; i++) chunks[i] = new RenderChunk(null, null, i);
            ViewFrustum.mcc$set$renderChunks(this, chunks);
        }

        RenderChunk at(int x, int y, int z) {
            return ViewFrustum.mcc$get$renderChunks(this)[(z * countChunksY + y) * countChunksX + x];
        }
    }

    @Test
    void anOwnGridMovesWithItsViewer() {
        OwnGrid grid = new OwnGrid(2); // 5 x 16 x 5 chunks
        grid.updateChunkPositions(8, 8);
        // 1.12.2's getBaseCoordinate: the chunk with index 0 stands at 0, those past the middle wrap to the other side
        assertEquals("0,48,0", at(grid.at(0, 3, 0)));
        assertEquals("16,0,-16", at(grid.at(1, 0, 4)));
        assertEquals("-32,240,32", at(grid.at(3, 15, 2)));
        grid.updateChunkPositions(8 + 16, 8);
        assertEquals("48,240,32", at(grid.at(3, 15, 2)), "the column that fell out in the west stands in the east");
        assertEquals("0,48,0", at(grid.at(0, 3, 0)), "the others stay");
        grid.deleteGlResources();
    }

    private static String at(RenderChunk chunk) {
        var p = chunk.getPosition();
        return p.getX() + "," + p.getY() + "," + p.getZ();
    }

    @Test
    void theLocalMarkOfAConnectionHasForgesName() {
        assertEquals("fml:isLocal", NetworkDispatcher.IS_LOCAL.name());
        assertSame(NetworkDispatcher.IS_LOCAL, io.netty.util.AttributeKey.valueOf("fml:isLocal"));
    }

    /** 1.12.2 answered null too when its Realms screens could not be loaded; every caller handles it. */
    @Test
    void thereIsNoRealmsNotice() {
        assertNull(new RealmsBridge().getNotificationScreen(null));
    }

    public static class RiverSquid extends legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySquid {
        public RiverSquid(legacyconnector.v1_12_2.net.minecraft.world.World world) {
            super(world);
        }
    }

    /** 1.12.2 asked for the class itself, had no creature of the air, and kept the first registration. */
    @Test
    void aCreatureSpawnsWhereItsOwnClassIsRegistered() {
        var registry = legacyconnector.v1_12_2.net.minecraft.entity.EntitySpawnPlacementRegistry.class;
        var ground = legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving.SpawnPlacementType.ON_GROUND;
        var water = legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving.SpawnPlacementType.IN_WATER;
        org.junit.jupiter.api.Assertions.assertNotNull(registry);
        java.util.function.Function<Class<?>, Object> at = legacyconnector.v1_12_2.net.minecraft.entity.EntitySpawnPlacementRegistry::getPlacementForEntity;
        org.junit.jupiter.api.Assertions.assertSame(water, at.apply(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySquid.class));
        org.junit.jupiter.api.Assertions.assertSame(water, at.apply(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian.class));
        org.junit.jupiter.api.Assertions.assertSame(ground, at.apply(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityBat.class));
        org.junit.jupiter.api.Assertions.assertSame(ground, at.apply(RiverSquid.class));
        legacyconnector.v1_12_2.net.minecraft.entity.EntitySpawnPlacementRegistry.setPlacementType(RiverSquid.class, water);
        legacyconnector.v1_12_2.net.minecraft.entity.EntitySpawnPlacementRegistry.setPlacementType(RiverSquid.class, ground);
        org.junit.jupiter.api.Assertions.assertSame(water, at.apply(RiverSquid.class));
    }

    /** No door has an item block, and each names its own item when it is picked. */
    @Test
    void everyDoorIsPickedAsItsItem() {
        Object[][] doors = {{legacyconnector.v1_12_2.net.minecraft.init.Blocks.OAK_DOOR, legacyconnector.v1_12_2.net.minecraft.init.Items.OAK_DOOR},
                {legacyconnector.v1_12_2.net.minecraft.init.Blocks.IRON_DOOR, legacyconnector.v1_12_2.net.minecraft.init.Items.IRON_DOOR},
                {legacyconnector.v1_12_2.net.minecraft.init.Blocks.SPRUCE_DOOR, legacyconnector.v1_12_2.net.minecraft.init.Items.SPRUCE_DOOR},
                {legacyconnector.v1_12_2.net.minecraft.init.Blocks.BIRCH_DOOR, legacyconnector.v1_12_2.net.minecraft.init.Items.BIRCH_DOOR},
                {legacyconnector.v1_12_2.net.minecraft.init.Blocks.JUNGLE_DOOR, legacyconnector.v1_12_2.net.minecraft.init.Items.JUNGLE_DOOR},
                {legacyconnector.v1_12_2.net.minecraft.init.Blocks.ACACIA_DOOR, legacyconnector.v1_12_2.net.minecraft.init.Items.ACACIA_DOOR},
                {legacyconnector.v1_12_2.net.minecraft.init.Blocks.DARK_OAK_DOOR, legacyconnector.v1_12_2.net.minecraft.init.Items.DARK_OAK_DOOR}};
        for (Object[] door : doors) {
            var block = (legacyconnector.v1_12_2.net.minecraft.block.Block) door[0];
            org.junit.jupiter.api.Assertions.assertSame(door[1], block.getItem(null, null, block.getDefaultState()).getItem(), String.valueOf(block.getRegistryName()));
        }
    }

    /** The lit lamp had no item of its own, the unlit one had. */
    @Test
    void aLitBlockHasNoItem() {
        var none = legacyconnector.v1_12_2.net.minecraft.init.Items.AIR;
        org.junit.jupiter.api.Assertions.assertSame(none, legacyconnector.v1_12_2.net.minecraft.item.Item.getItemFromBlock(legacyconnector.v1_12_2.net.minecraft.init.Blocks.LIT_REDSTONE_LAMP));
        org.junit.jupiter.api.Assertions.assertNotSame(none, legacyconnector.v1_12_2.net.minecraft.item.Item.getItemFromBlock(legacyconnector.v1_12_2.net.minecraft.init.Blocks.REDSTONE_LAMP));
        org.junit.jupiter.api.Assertions.assertTrue(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Blocks.LIT_REDSTONE_ORE).isEmpty());
    }
}
