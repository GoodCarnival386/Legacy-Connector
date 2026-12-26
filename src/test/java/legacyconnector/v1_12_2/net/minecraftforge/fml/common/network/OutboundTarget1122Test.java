package legacyconnector.v1_12_2.net.minecraftforge.fml.common.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.FMLOutboundHandler.OutboundTarget;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;
import org.junit.jupiter.api.Test;

/** FMLOutboundHandler.write: where a message without a target, or with one its side cannot use, goes. */
class OutboundTarget1122Test {
    @Test
    void aClientSendsToTheServerAndAServerNeedsATarget() {
        assertEquals(OutboundTarget.TOSERVER, OutboundTarget.mcc$checked(null, Side.CLIENT));
        assertEquals(OutboundTarget.TOSERVER, OutboundTarget.mcc$checked(OutboundTarget.ALL, Side.CLIENT));
        assertEquals(OutboundTarget.ALL, OutboundTarget.mcc$checked(OutboundTarget.ALL, Side.SERVER));
        assertEquals(OutboundTarget.NOWHERE, OutboundTarget.mcc$checked(OutboundTarget.NOWHERE, Side.SERVER));
        assertThrows(FMLNetworkException.class, () -> OutboundTarget.mcc$checked(null, Side.SERVER));
        assertThrows(FMLNetworkException.class, () -> OutboundTarget.mcc$checked(OutboundTarget.TOSERVER, Side.SERVER));
    }
}
