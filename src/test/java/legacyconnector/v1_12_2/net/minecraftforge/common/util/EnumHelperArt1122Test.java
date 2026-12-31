package legacyconnector.v1_12_2.net.minecraftforge.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityPainting;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code EnumHelper.addArt} makes a painting constant with the given title, size and place in the sheet. */
class EnumHelperArt1122Test {
    @BeforeAll
    static void bootstrap() {
        GameForTests.boot();
    }

    @Test
    void theAddedPaintingHasItsValues() {
        var art = EnumHelper.addArt("ANSWERS_ART", "AnswersArt", 32, 48, 64, 80);
        assertEquals("ANSWERS_ART", art.name());
        assertEquals("AnswersArt", art.title);
        assertEquals(32, art.sizeX);
        assertEquals(48, art.sizeY);
        assertEquals(64, art.offsetX);
        assertEquals(80, art.offsetY);
        assertTrue(Arrays.asList(EntityPainting.EnumArt.values()).contains(art));
    }
}
