package legacyconnector.v1_20_1.net.minecraftforge.client.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/** Forge 37 to 40's bakery API shape: addSpecialModel is static, getSpecialModels an instance method (Integrated Dynamics calls it on the bakery). */
class ForgeModelBakeryShapeTest {
    @Test
    void getSpecialModelsIsAnInstanceMethodAndAddSpecialModelStatic() throws Exception {
        assertFalse(Modifier.isStatic(ForgeModelBakery.class.getMethod("getSpecialModels").getModifiers()));
        assertTrue(Modifier.isStatic(ForgeModelBakery.class.getMethod("addSpecialModel", net.minecraft.resources.ResourceLocation.class).getModifiers()));
        assertTrue(Modifier.isStatic(ForgeModelBakery.class.getMethod("specialModels").getModifiers()));
    }
}
