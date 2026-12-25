package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.lang.reflect.Proxy;
import legacyconnector.v1_12_2.net.minecraft.entity.IMerchant;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerMerchant;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

/** The trade chosen in a mod's trading screen reaches the mod's own container. */
class VanillaPayloads1122Test {
    @org.junit.jupiter.api.BeforeAll
    static void game(@org.junit.jupiter.api.io.TempDir java.nio.file.Path gameDir) {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    private static final class Trader extends ContainerMerchant {
        int selected = -1;

        Trader() {
            super((IMerchant) Proxy.newProxyInstance(IMerchant.class.getClassLoader(), new Class<?>[] {IMerchant.class}, (p, m, a) -> null), null);
        }

        @Override
        public void setCurrentRecipeIndex(int index) {
            selected = index;
        }
    }

    @Test
    void theSelectedTradeIsSet() {
        Trader trader = new Trader();
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        buffer.writeInt(3);
        assertTrue(VanillaPayloads1122.server("MC|TrSel", buffer, trader));
        assertEquals(3, trader.selected);
    }

    @Test
    void otherChannelsAreLeftAlone() {
        assertFalse(VanillaPayloads1122.server("MC|Unknown", new PacketBuffer(Unpooled.buffer()), null));
        assertFalse(VanillaPayloads1122.handle("somemod", new byte[0], legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side.SERVER, null));
    }
}
