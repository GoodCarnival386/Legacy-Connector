package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Mods read the ore recipes' private fields by number ({@code ModLoader.getPrivateValue(ShapedOreRecipe.class, recipe, 4)}): Forge's order counts. */
class OreRecipeFieldOrderTest {
    private static List<String> fields(Class<?> c) {
        return Arrays.stream(c.getDeclaredFields()).map(java.lang.reflect.Field::getName).filter(n -> !n.startsWith("mcc$")).toList();
    }

    @Test
    void forgesOrder() {
        List<String> shaped = List.of("MAX_CRAFT_GRID_WIDTH", "MAX_CRAFT_GRID_HEIGHT", "output", "input", "width", "height", "mirrored");
        assertEquals(shaped, fields(legacyconnector.v1_7_10.net.minecraftforge.oredict.ShapedOreRecipe.class));
        assertEquals(shaped, fields(legacyconnector.v1_12_2.net.minecraftforge.oredict.ShapedOreRecipe.class).subList(0, 7));
        assertEquals(List.of("output", "input"), fields(legacyconnector.v1_7_10.net.minecraftforge.oredict.ShapelessOreRecipe.class));
    }
}
