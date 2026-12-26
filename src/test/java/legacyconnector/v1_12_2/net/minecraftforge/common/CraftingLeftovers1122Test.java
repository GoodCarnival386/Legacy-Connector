package legacyconnector.v1_12_2.net.minecraftforge.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.PlacingItems;

class CraftingLeftovers1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    public static class Listener {
        final List<ItemStack> destroyed = new ArrayList<>();

        @SubscribeEvent
        public void onDestroy(PlayerDestroyItemEvent e) {
            destroyed.add(e.getOriginal());
        }
    }

    @Test
    void aToolThatBreaksInTheGridIsAnnounced() {
        var item = new PlacingItems.Wearing();
        var listener = new Listener();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            assertEquals(1, ForgeHooks.getContainerItem(new ItemStack(item, 1, 0)).getItemDamage());
            assertTrue(listener.destroyed.isEmpty());
            assertTrue(ForgeHooks.getContainerItem(new ItemStack(item, 1, 1)).isEmpty());
            assertEquals(1, listener.destroyed.size());
            assertEquals(2, listener.destroyed.get(0).getItemDamage());
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }
}
