package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation;
import org.junit.jupiter.api.Test;

/** Which registered models have to be chosen per stack: those of metadata values without an item of their own, when they differ from the base model. */
class UnlistedMetaModels1122Test {
    private static ModelResourceLocation model(String name) {
        return new ModelResourceLocation("mod:" + name, "inventory");
    }

    @Test
    void aBrushWhoseDamageIsItsPaint() {
        var registered = new Int2ObjectOpenHashMap<ModelResourceLocation>();
        registered.put(0, model("brush"));
        for (int dye = 1; dye <= 40; dye++) registered.put(dye, model("brush_dyed"));
        var chosen = ModelLoader.mcc$unlisted(registered, meta -> meta == 0);
        assertEquals(40, chosen.size());
        assertEquals(Set.of("mod:brush_dyed#inventory"), Set.copyOf(chosen.values().stream().map(Object::toString).toList()));
    }

    @Test
    void listedSubtypesAndRepeatedBaseModelsNeedNoChoice() {
        var registered = new Int2ObjectOpenHashMap<ModelResourceLocation>();
        registered.put(0, model("a"));
        registered.put(1, model("b"));
        registered.put(2, model("a"));
        registered.put((int) Short.MAX_VALUE, model("c"));
        assertTrue(ModelLoader.mcc$unlisted(registered, meta -> meta < 2).isEmpty());
        assertTrue(ModelLoader.mcc$unlisted(null, meta -> false).isEmpty());
    }
}
