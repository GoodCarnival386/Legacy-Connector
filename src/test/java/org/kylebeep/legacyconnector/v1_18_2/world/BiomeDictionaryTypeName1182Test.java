package org.kylebeep.legacyconnector.v1_18_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Forge took any string as a biome dictionary type name; its common tag path keeps only the characters a tag path can hold. */
class BiomeDictionaryTypeName1182Test {
    @Test
    void anyTypeNameGivesAValidTagPath() {
        assertEquals("is_hot", BiomeDictionary1182.Type.tagPath("HOT"));
        // a name built from an object's default toString() (Mythic Botany's Alfheim types)
        assertEquals("is_mythicbotany.mythicbotany_177aef9d_alfheim", BiomeDictionary1182.Type.tagPath("MYTHICBOTANY.MYTHICBOTANY@177AEF9D_ALFHEIM"));
        assertEquals("is_two_words", BiomeDictionary1182.Type.tagPath("TWO WORDS"));
    }

    /** The keys hash by identity: without an order of its own the set came in another one at every start. */
    @Test
    void theBiomesOfATypeComeByName() {
        var type = BiomeDictionary1182.Type.getType("LEGACYCONNECTOR_ORDER_TEST");
        var names = new java.util.ArrayList<String>();
        for (int i = 0; i < 24; i++) {
            String path = "biome_" + (char) ('a' + i);
            names.add(path);
        }
        var shuffled = new java.util.ArrayList<>(names);
        java.util.Collections.shuffle(shuffled, new java.util.Random(7));
        for (String path : shuffled) BiomeDictionary1182.addTypes(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ordertest", path)), type);
        assertEquals(names, BiomeDictionary1182.getBiomes(type).stream().map(k -> k.location().getPath()).toList());
    }
}
