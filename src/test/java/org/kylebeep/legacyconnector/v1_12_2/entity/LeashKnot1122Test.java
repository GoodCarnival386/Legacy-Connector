package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLeashKnot;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/** A mod's own leash knot sits in the middle of its block however it is placed; numbers from 1.12.2's EntityLeashKnot. */
class LeashKnot1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void legacyCodePlacesItInTheMiddleOfTheBlock() {
        var knot = new ModKnot();
        knot.setPosition(816.0, 149.0, -0.2);
        assertAt(816.5, 149.5, -0.5, knot);
        assertEquals(new BlockPos(816, 149, -1), knot.getHangingPosition());
        knot.setLocationAndAngles(-3.9, 5.99, 7.0, 0.0F, 0.0F);
        assertAt(-3.5, 5.5, 7.5, knot);
        assertEquals(new BlockPos(-4, 5, 7), knot.getHangingPosition());
    }

    @Test
    void theGamePlacesItsHostThereToo() throws ReflectiveOperationException {
        var host = host();
        var knot = new ModKnot(host);
        host.moveTo(816.0, 149.0, -0.2, 0.0F, 0.0F); // /summon and the spawn packet
        assertEquals(new Vec3(816.5, 149.5, -0.5), host.position());
        assertEquals(new BlockPos(816, 149, -1), knot.getHangingPosition());
        // 1.12.2: 0.1875 to each side, from 0.125 below the middle to 0.375 above it
        assertEquals(new AABB(816.3125, 149.375, -0.6875, 816.6875, 149.875, -0.3125), host.getBoundingBox());
        // where the game's own knot, 0.375 up in the block, holds a lead (0.2 above itself)
        assertEquals(149.575, host.getRopeHoldPosition(1.0F).y, 1.0E-6);
        assertEquals(816.5, host.getRopeHoldPosition(1.0F).x, 1.0E-6);
    }

    @Test
    void itsSavedDataHoldsNoBlockAndMovesNothing() {
        var knot = new ModKnot();
        knot.setPosition(10.5, 64.5, 3.5);
        knot.read(new NBTTagCompound());
        assertEquals(new BlockPos(10, 64, 3), knot.getHangingPosition());
        var tag = new NBTTagCompound();
        knot.write(tag);
        assertFalse(tag.hasKey("TileX"));
    }

    @Test
    void itIsDrawnUpToThirtyTwoBlocksAway() {
        assertTrue(new ModKnot().isInRangeToRenderDist(1023.0));
        assertFalse(new ModKnot().isInRangeToRenderDist(1024.0));
        assertTrue(Hosts1122.answers(ModKnot.class, "isInRangeToRenderDist", double.class), "the host has to ask it");
    }

    private static void assertAt(double x, double y, double z, Entity e) {
        assertEquals(x, e.mcc$x(), 1.0E-9);
        assertEquals(y, e.mcc$y(), 1.0E-9);
        assertEquals(z, e.mcc$z(), 1.0E-9);
    }

    /** A host without a level: only what placing it reads. */
    private static EntityHost1122 host() throws ReflectiveOperationException {
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        var host = (EntityHost1122) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(EntityHost1122.class);
        set(host, "position", Vec3.ZERO);
        set(host, "blockPosition", net.minecraft.core.BlockPos.ZERO);
        set(host, "chunkPosition", new ChunkPos(SectionPos.blockToSectionCoord(0), 0));
        set(host, "levelCallback", EntityInLevelCallback.NULL);
        set(host, "dimensions", EntityDimensions.scalable(0.5F, 0.5F));
        return host;
    }

    private static void set(Object host, String name, Object value) throws ReflectiveOperationException {
        var field = net.minecraft.world.entity.Entity.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(host, value);
    }

    private static final class ModKnot extends EntityLeashKnot {
        private ModKnot() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        private ModKnot(EntityHost1122 host) throws ReflectiveOperationException {
            super(host);
            var legacy = EntityHost1122.class.getDeclaredField("legacy");
            legacy.setAccessible(true);
            legacy.set(host, this);
            EntityBridge1122.bind(this, host);
        }

        private void read(NBTTagCompound tag) {
            readEntityFromNBT(tag);
        }

        private void write(NBTTagCompound tag) {
            writeEntityToNBT(tag);
        }
    }
}
