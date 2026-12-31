package org.kylebeep.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class GameEvents1182Test {
    @Test
    void aListenerIsHandedTheBlockAndNoSourceStaysNone() {
        assertEquals(new BlockPos(-1, 64, 2), GameEvents1182.position(new Vec3(-0.5, 64.5, 2.5)));
        assertNull(GameEvents1182.noListener(null, null, null));
        assertNull(GameEvents1182.getListener(null, null, null), "no server level, as on a client");
    }

    @Test
    void aPositionSourceAnswersThePointToTheGameAndTheBlockToTheMod() {
        assertEquals(java.util.Optional.of(new Vec3(12.5, 100.5, -0.5)), GameEvents1182.points(java.util.Optional.of(new BlockPos(12, 100, -1))));
        assertEquals(java.util.Optional.empty(), GameEvents1182.points(java.util.Optional.empty()));
        assertEquals(java.util.Optional.of(new BlockPos(12, 100, -1)),
                GameEvents1182.getPosition(new net.minecraft.world.level.gameevent.BlockPositionSource(new BlockPos(12, 100, -1)), null));
    }
}
