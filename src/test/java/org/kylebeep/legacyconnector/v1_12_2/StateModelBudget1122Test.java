package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Which blocks get models for the states their metadata does not hold when a pack wants more than the budget, and which variants a file names. */
class StateModelBudget1122Test {
    private static Assets1122.WantedModels block(String name, int models) {
        return new Assets1122.WantedModels(ResourceLocation.parse("a:" + name), models, Map.of());
    }

    @Test
    void theBlocksThatNeedFewModelsComeFirst() {
        List<String> refused = new ArrayList<>();
        var granted = Assets1122.withinBudget(List.of(block("machine", 900), block("wire", 400), block("stairs", 16), block("fence", 15)), 1000,
                (w, used) -> refused.add(w.block().getPath() + " " + used));
        assertEquals(List.of("fence", "stairs", "wire"), granted.stream().map(w -> w.block().getPath()).toList());
        assertEquals(List.of("machine 431"), refused);
    }

    @Test
    void everyBlockGetsItsModelsWithinTheBudget() {
        assertEquals(2, Assets1122.withinBudget(List.of(block("b", 500), block("a", 500)), 1000, (w, used) -> { throw new AssertionError(w); }).size());
    }

    @Test
    void aVariantNamedByOneKeyForSeveralProperties() {
        var file = JsonParser.parseString("{'forge_marker':1,'variants':{'axis':{'x':{},'y':{}},'cut':{'true,wood=oak':{'model':'a:b'}}}}").getAsJsonObject();
        file.getAsJsonObject("variants").getAsJsonObject("axis").add("x", JsonParser.parseString("{'x':90}"));
        assertTrue(Assets1122.namesVariant(file, "axis=x,cut=true,wood=oak"));
        assertFalse(Assets1122.namesVariant(file, "axis=x,cut=true,wood=fir"));
        assertFalse(Assets1122.namesVariant(file, "axis=x,cut=true,wood=oak,lit=true"));
        assertEquals("a:b", Assets1122.mergedVariant(file, Map.of("axis", "x", "cut", "true", "wood", "oak")).get("model").getAsString());
    }
}
