package org.kylepitcock.legacyconnector.v1_16_5.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testentries.OwnRowsList1165;

/**
 * 1.16's {@code renderList(...)} on a list class that does not declare it (a mod's own render, or {@code super.renderList} from its override) draws
 * Minecraft's rows. It must not dispatch virtually: the mod's override is reached through its 1.21.1 bridge, which would run it (and its super call) again.
 */
class GuiLists1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void renderListDrawsMinecraftsRowsNotTheModsBridge() {
        OwnRowsList1165 list = new OwnRowsList1165();
        GuiLists1165.renderRows(list, null, 0, 0, 0.0F);
        assertEquals(0, list.ownRows, "the mod's override (its bridge) must not run");
        assertTrue(list.rowWidthAsked > 0, "Minecraft's renderListItems ran (it asks the row width)");
    }
}
