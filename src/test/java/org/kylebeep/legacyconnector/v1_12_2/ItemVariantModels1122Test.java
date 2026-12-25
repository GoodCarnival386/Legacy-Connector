package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * A variant of a blockstate file an item registered ("mod:upgrade#upgrade=solar", no model file of that name) is loaded as the model written for that
 * variant. Its variant was dropped: the game was asked for models/item/upgrade.json, which no such mod has, and the mod's own lookups got that.
 */
class ItemVariantModels1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aBlockstateVariantIsItsOwnModel() {
        var solar = new ModelResourceLocation("variantmod:upgrade", "upgrade=solar");
        var plain = new ResourceLocation("variantmod", "clip");
        ModelLoader.registerItemVariants(new Item(), solar, plain);
        assertEquals("variantmod:item/upgrade", ModelLoader.mcc$allItemVariantModels().get(solar.toString()).toString(), "nothing written: the file");

        var written = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("variantmod", "item/lc1122/mesh/upgrade_upgrade_solar");
        Assets1122.noteVariantModel(solar.toString(), written);
        var models = ModelLoader.mcc$allItemVariantModels();
        assertEquals(written, models.get(solar.toString()));
        assertEquals("variantmod:item/clip", models.get(plain.toString()).toString());
    }
}
