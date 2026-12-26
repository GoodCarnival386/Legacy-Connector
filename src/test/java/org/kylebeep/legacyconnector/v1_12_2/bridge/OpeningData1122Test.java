package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.gui.EnchantingTable1122;

/** An older NeoForge 21.1 sends the enchanting table's window without opening data. */
class OpeningData1122Test {
    @Test
    void noDataIsTheEnchantingTable() {
        assertEquals(EnchantingTable1122.ID, GuiBridge1122.opened(null));
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf("somemod");
        buf.writeVarInt(4);
        assertEquals("somemod", GuiBridge1122.opened(buf));
        assertEquals(4, buf.readVarInt(), "the rest is still there");
    }
}
