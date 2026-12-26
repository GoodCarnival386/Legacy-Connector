package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.BareKinds1710;
import testmod1710.GridWorld1710;

/** A mod's stairs, portal and moving piston do what 1.7.10's classes did (read from their bytecode). */
class OwnShapes1710Test {
    private GridWorld1710 world;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void grid() throws Exception {
        world = Allocated.of(GridWorld1710.class).reset();
    }

    private static Vec3 at(double x, double y, double z) {
        return Vec3.createVectorHelper(x, y, z);
    }

    @Test
    void aRayPassesTheOpenCornerOfStairs() {
        var stairs = new BareKinds1710.Stairs(Blocks.stone);
        world.setBlock(0, 64, 0, stairs, 0, 3);
        // direction 0 rises towards +x: the upper half at low x is open
        assertNull(stairs.collisionRayTrace(world, 0, 64, 0, at(0.25, 64.75, -1.0), at(0.25, 64.75, 2.0)));
        assertNotNull(stairs.collisionRayTrace(world, 0, 64, 0, at(0.75, 64.75, -1.0), at(0.75, 64.75, 2.0)));
        var step = stairs.collisionRayTrace(world, 0, 64, 0, at(0.25, 66.0, 0.25), at(0.25, 63.0, 0.25));
        assertEquals(64.5, step.hitVec.yCoord, 1.0E-6);
        assertEquals(1, step.sideHit);
        world.setBlockMetadataWithNotify(0, 64, 0, 4, 3);
        assertNotNull(stairs.collisionRayTrace(world, 0, 64, 0, at(0.25, 64.75, -1.0), at(0.25, 64.75, 2.0)), "upside down the upper half is whole");
        assertNull(stairs.collisionRayTrace(world, 0, 64, 0, at(0.25, 64.25, -1.0), at(0.25, 64.25, 2.0)));
    }

    @Test
    void aModsPortalGoesOutBesideAChange() {
        var portal = new BareKinds1710.Portal();
        world.setBlock(0, 64, 0, portal, 1, 3);
        portal.onNeighborBlockChange(world, 0, 64, 0, Blocks.stone);
        assertSame(Blocks.air, world.getBlock(0, 64, 0));
        world.setBlock(0, 64, 0, portal, 3, 3);
        portal.onNeighborBlockChange(world, 0, 64, 0, Blocks.stone);
        assertSame(portal, world.getBlock(0, 64, 0), "no direction the game knows");
    }

    @Test
    void aMovingPistonWithoutLoadGoesAtAClick() {
        var moving = new BareKinds1710.Moving();
        world.setBlock(0, 64, 0, moving, 0, 3);
        assertFalse(moving.canPlaceBlockAt(world, 0, 64, 0));
        assertEquals(-1, moving.getRenderType());
        assertNull(moving.getCollisionBoundingBoxFromPool(world, 0, 64, 0));
        assertTrue(moving.getDrops(world, 0, 64, 0, 0, 0).isEmpty());
        assertTrue(moving.onBlockActivated(world, 0, 64, 0, null, 1, 0.5F, 0.5F, 0.5F));
        assertSame(Blocks.air, world.getBlock(0, 64, 0));
    }
}
