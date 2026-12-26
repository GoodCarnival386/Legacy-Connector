package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.TRSRTransformation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge's item transform is a model state too: a mod's model answers one as its default state (AE2's memory card). */
class TransformModelState1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void itPosesTheWholeModelAndNoPartOfIt() {
        var state = TRSRTransformation.identity().toItemTransform();
        var whole = state.apply(Optional.empty());
        assertTrue(whole.isPresent());
        assertEquals(TRSRTransformation.identity().getMatrix(), whole.get().getMatrix());
        assertTrue(state.apply(Optional.of(TransformType.GUI)).isEmpty());
    }
}
