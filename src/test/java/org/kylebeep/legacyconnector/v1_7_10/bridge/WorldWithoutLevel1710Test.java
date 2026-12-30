package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.client.multiplayer.ChunkProviderClient;
import legacyconnector.v1_7_10.net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.core.component.DataComponents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Discs1710;

/** A client world a mod builds itself answers from its own info, and what a disc is called. */
class WorldWithoutLevel1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theTimeIsTheInfos() {
        var world = new WorldClient(null, null, 0, null, null);
        assertEquals(world.getWorldInfo().getWorldTotalTime(), world.getTotalWorldTime());
        assertEquals(world.getWorldInfo().getWorldTime(), world.getWorldTime());
    }

    @Test
    void theClientsChunkProviderIsThere() throws Exception {
        var field = WorldClient.class.getDeclaredField("clientChunkProvider");
        field.setAccessible(true);
        assertInstanceOf(ChunkProviderClient.class, field.get(new WorldClient(null, null, 0, null, null)));
    }

    @Test
    void aSongIsCalledWhatTheDiscSays() {
        new Discs1710.Plain("lc_test_named") {
            @Override
            public String getRecordNameLocal() {
                return "A band - A song";
            }
        };
        Map<String, Supplier<byte[]>> out = new LinkedHashMap<>();
        Records1710.contribute(out);
        assertTrue(out.values().stream().map(b -> JsonParser.parseString(new String(b.get(), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("description"))
                .anyMatch(d -> d.get("translate").getAsString().equals("item.record.lc_test_named.desc") && d.has("fallback")
                        && d.get("fallback").getAsString().equals("A band - A song")));
    }

    @Test
    void theDiscsOwnTooltipNamesIt() throws Exception {
        var properties = ItemBridge.class.getDeclaredMethod("properties", legacyconnector.v1_7_10.net.minecraft.item.Item.class);
        properties.setAccessible(true);
        var made = (net.minecraft.world.item.Item.Properties) properties.invoke(null, new Discs1710.Plain("lc_test_tooltip"));
        var build = net.minecraft.world.item.Item.Properties.class.getDeclaredMethod("buildAndValidateComponents");
        build.setAccessible(true);
        var song = ((net.minecraft.core.component.DataComponentMap) build.invoke(made)).get(DataComponents.JUKEBOX_PLAYABLE);
        assertEquals(false, song.showInTooltip());
    }
}
