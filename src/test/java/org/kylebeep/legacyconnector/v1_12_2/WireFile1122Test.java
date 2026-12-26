package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's redstone wire under vanilla's name has no blockstate file: 1.12.2 drew it with the game's, a line towards what it connects to. */
class WireFile1122Test {
    @BeforeAll static void boot() throws Exception {
        GameForTests.boot();
    }

    private static List<String> parts(String north, String east, String south, String west) {
        JsonObject file = Assets1122.gameFile(new legacyconnector.v1_12_2.net.minecraft.block.BlockRedstoneWire());
        List<String> out = new ArrayList<>();
        for (JsonElement e : file.getAsJsonArray("multipart")) {
            JsonObject part = e.getAsJsonObject();
            if (Assets1122.whenMatches(part.getAsJsonObject("when"), Map.of("north", north, "east", east, "south", south, "west", west))) {
                out.add(part.getAsJsonObject("apply").get("model").getAsString());
            }
        }
        return out;
    }

    @Test
    void aWireAloneIsADot() {
        assertEquals(List.of("redstone_dot"), parts("none", "none", "none", "none"));
    }

    @Test
    void aWireBetweenTwoIsALine() {
        assertEquals(List.of("redstone_side_alt1", "redstone_side1"), parts("none", "side", "none", "side"));
        assertEquals(List.of("redstone_side_alt1", "redstone_side1"), parts("none", "side", "none", "none"), "the end of a line is a whole line");
    }

    @Test
    void aCornerHasTheDotAndAClimbingWireItsUpright() {
        assertEquals(List.of("redstone_dot", "redstone_side0", "redstone_side_alt1"), parts("side", "side", "none", "none"));
        assertEquals(List.of("redstone_side0", "redstone_side_alt0", "redstone_up"), parts("up", "none", "none", "none"));
    }

    @Test
    void theOldNamesHaveModelsAndOtherBlocksNoFile() {
        for (String name : List.of("redstone_dot", "redstone_side0", "redstone_side1", "redstone_side_alt0", "redstone_side_alt1", "redstone_up")) {
            assertEquals(true, Assets1122.VANILLA_MODEL_NAMES.containsKey("block/" + name), name);
        }
        assertNull(Assets1122.gameFile(new legacyconnector.v1_12_2.net.minecraft.block.Block(legacyconnector.v1_12_2.net.minecraft.block.material.Material.ROCK)));
    }
}
