package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A mod's own crosshair search writes null for the air; the game gets a miss, so that the click still swings. */
class WrittenAirTargetTest {
    @Test
    void aWrittenNullIsAMissAheadOfTheEyes() {
        HitResult hit = LegacyRendererOverrides.written(null, new Vec3(0, 70, 0), new Vec3(0, 0, 1));
        assertEquals(HitResult.Type.MISS, hit.getType());
        assertEquals(new Vec3(0, 70, 5), hit.getLocation());
    }

    @Test
    void aWrittenTargetStays() {
        HitResult mine = net.minecraft.world.phys.BlockHitResult.miss(Vec3.ZERO, net.minecraft.core.Direction.UP, net.minecraft.core.BlockPos.ZERO);
        assertSame(mine, LegacyRendererOverrides.written(mine, new Vec3(0, 70, 0), new Vec3(0, 0, 1)));
    }
}
