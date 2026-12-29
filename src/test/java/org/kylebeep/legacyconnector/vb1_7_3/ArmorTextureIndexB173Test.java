package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** A mod's armor item may name a render index that no {@code ModLoader.AddArmor} call gave out; the item is registered all the same. */
class ArmorTextureIndexB173Test {
    @Test
    void anUnknownIndexHasASetToo() {
        assertEquals("diamond", ContentB173.armorTexture(3));
        int own = ContentB173.armorTexture("armor_texture_index_test");
        assertEquals("armor_texture_index_test", ContentB173.armorTexture(own));
        assertEquals("cloth", ContentB173.armorTexture(own + 1));
        assertEquals("cloth", ContentB173.armorTexture(-1));
    }
}
