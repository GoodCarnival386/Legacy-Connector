package org.kylebeep.legacyconnector.compat.jade;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.mcp.mobius.waila.api.event.WailaTooltipEvent;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A listener of Waila's tooltip event sees every provider's line in one list, and what it leaves is shown. */
public class WailaTooltipEvent1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Hider {
        final List<String> seen = new ArrayList<>();

        @SubscribeEvent
        public void tip(WailaTooltipEvent event) {
            seen.addAll(event.getCurrentTip());
            event.getCurrentTip().removeIf(line -> line.startsWith("Tier"));
            event.getCurrentTip().add("Unknown");
        }
    }

    @Test
    void whatTheListenerLeavesIsShown() {
        var hider = new Hider();
        MinecraftForge.EVENT_BUS.register(hider);
        try {
            assertEquals(List.of("Furnace", "Fuel: 3", "Mod", "Unknown"),
                    LegacyJade1122.told(List.of("Furnace"), List.of("Tier 2", "Fuel: 3"), List.of("Mod"), null));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(hider);
        }
        assertEquals(List.of("Furnace", "Tier 2", "Fuel: 3", "Mod"), hider.seen);
    }
}
