package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The respawn search through 1.20.1's method: a position (what hooks answer) and the game's angle beside it. */
class LegacyRespawnTest {
    private static final BlockPos BED = new BlockPos(1, 64, 1);

    private static Optional<ServerPlayer.RespawnPosAngle> search(LegacyRespawn.Finder player, Optional<ServerPlayer.RespawnPosAngle> game) {
        return LegacyRespawn.find(player, null, BED, 0F, false, false, () -> game);
    }

    @Test
    void theGamesAnswerKeepsItsAngleAndAHooksOwnCounts() {
        var found = Optional.of(new ServerPlayer.RespawnPosAngle(new Vec3(1.5, 64, 2.5), 33F));
        assertSame(found, search(LegacyRespawn::vanilla, found));
        assertTrue(search(LegacyRespawn::vanilla, Optional.empty()).isEmpty());
        assertTrue(search((l, p, a, f, k) -> Optional.empty(), found).isEmpty(), "a hook that refuses the place");
        Vec3 own = new Vec3(9.5, 70, 9.5);
        assertEquals(own, search((l, p, a, f, k) -> Optional.of(own), Optional.empty()).orElseThrow().position());
    }
}
