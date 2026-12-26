package legacyconnector.v1_7_10.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityDaylightDetector;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.GridWorld1710;
import testmod1710.Sensors1710;

/** What a mod's daylight sensor, portal frame and brewing stand inherit from 1.7.10's blocks: the signal, and what a comparator reads. */
class Sensors1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static GridWorld1710 world() throws Exception {
        return Allocated.of(GridWorld1710.class).reset();
    }

    @Test
    void aSensorsMetadataIsItsSignal() throws Exception {
        var world = world();
        var sensor = new Sensors1710.Inverted();
        world.setBlock(0, 64, 0, sensor, 11, 3);
        assertTrue(sensor.canProvidePower());
        assertEquals(11, sensor.isProvidingWeakPower(world, 0, 64, 0, 1));
        assertEquals(0.375D, sensor.getBlockBoundsMaxY(), 1.0E-6D);
    }

    /** BlockDaylightDetector.func_149957_e: round(sky * cos(angle drawn a fifth towards noon)), 0 to 15. */
    @Test
    void theSignalFollowsTheSun() {
        assertEquals(15, BlockDaylightDetector.mcc$power(15, 0.0F));
        assertEquals(5, BlockDaylightDetector.mcc$power(15, (float) Math.PI / 2.0F));
        assertEquals(5, BlockDaylightDetector.mcc$power(15, (float) Math.PI * 1.5F));
        assertEquals(0, BlockDaylightDetector.mcc$power(4, (float) Math.PI));
        assertEquals(0, BlockDaylightDetector.mcc$power(-3, 0.0F));
    }

    @Test
    void itsTileEntityHasTheSignalWorkedOut() throws Exception {
        var world = world();
        var sensor = new Sensors1710.Inverted();
        var tile = assertInstanceOf(TileEntityDaylightDetector.class, sensor.createNewTileEntity(world, 0));
        world.setBlock(0, 64, 0, sensor, 0, 3);
        world.setTileEntity(0, 64, 0, tile);
        tile.updateEntity();
        assertEquals(1, sensor.asked);
    }

    @Test
    void aComparatorReadsAPortalFrame() throws Exception {
        var world = world();
        var frame = new Sensors1710.Frame();
        assertTrue(frame.hasComparatorInputOverride());
        world.setBlock(0, 64, 0, frame, 2, 3);
        assertEquals(0, frame.getComparatorInputOverride(world, 0, 64, 0, 0));
        world.setBlock(0, 64, 0, frame, 6, 3);
        assertEquals(15, frame.getComparatorInputOverride(world, 0, 64, 0, 0));
    }

    @Test
    void aComparatorReadsABrewingStand() throws Exception {
        var stand = new Sensors1710.Stand();
        assertTrue(stand.hasComparatorInputOverride());
        assertEquals(0, stand.getComparatorInputOverride(world(), 0, 64, 0, 0), "no tile entity there");
    }
}
