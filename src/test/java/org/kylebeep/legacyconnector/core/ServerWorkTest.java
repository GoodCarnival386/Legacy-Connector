package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ServerWorkTest {
    @Test
    void aStepOfTheGamesGenerationIsTheServersSideAndNoLegacyGenerator() {
        assertFalse(ServerWork.serverSide());
        assertEquals("cow", ServerWork.step(() -> {
            assertTrue(ServerWork.serverSide());
            assertFalse(ServerWork.active(), "waiting for chunks goes by legacy generators alone");
            return ServerWork.step(() -> "cow");
        }));
        assertFalse(ServerWork.serverSide());
    }

    @Test
    void aFailedStepLeavesNoMark() {
        assertThrows(IllegalStateException.class, () -> ServerWork.step(() -> {
            throw new IllegalStateException();
        }));
        assertFalse(ServerWork.serverSide());
    }

    @Test
    void bothOldLoadersAnswerServerThere() {
        assertEquals(legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side.SERVER,
                ServerWork.step(() -> legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLCommonHandler.instance().getEffectiveSide()));
        assertEquals(legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side.SERVER,
                ServerWork.step(() -> legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler.instance().getEffectiveSide()));
    }
}
