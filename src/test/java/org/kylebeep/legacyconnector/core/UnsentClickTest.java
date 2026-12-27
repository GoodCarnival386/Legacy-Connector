package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A click whose packet is not sent leaves no block waiting for an answer that never comes; those of a click before it go on waiting. */
class UnsentClickTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void onlyTheUnsentClickIsForgotten() throws Exception {
        var player = Allocated.of(LocalPlayer.class);
        Allocated.set(player, net.minecraft.world.entity.Entity.class, "position", net.minecraft.world.phys.Vec3.ZERO);
        var predictions = new BlockStatePredictionHandler();
        BlockPos sent = new BlockPos(1, 64, 1), unsent = new BlockPos(2, 64, 2);
        predictions.startPredicting();
        predictions.retainKnownServerState(sent, Blocks.STONE.defaultBlockState(), player);
        predictions.close();
        predictions.startPredicting();
        predictions.retainKnownServerState(unsent, Blocks.STONE.defaultBlockState(), player);
        ClientPrediction.forget(predictions, predictions.currentSequence());
        predictions.close();
        assertFalse(predictions.updateKnownServerState(unsent, Blocks.DIRT.defaultBlockState()), "the server's word goes to the world at once");
        assertTrue(predictions.updateKnownServerState(sent, Blocks.DIRT.defaultBlockState()), "still waiting for its answer");
    }
}
