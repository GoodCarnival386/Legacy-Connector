package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The names of a 1.12.2 mod that runs beside its newer copy: its code sees its own, the modern game the unit's. */
class UnitIds1122Test {
    @AfterEach
    void none() {
        UnitIds1122.use("");
    }

    @Test
    void legacyNamesBecomeTheUnitsAndBack() {
        UnitIds1122.use("magic=magic_l1122");
        ResourceLocation altar = new ResourceLocation("Magic", "altar");
        assertEquals("magic:altar", altar.toString());
        assertEquals("magic_l1122:altar", altar.mcc$modern().toString());
        assertEquals(altar, new ResourceLocation("magic_l1122:altar"), "a modern id read by legacy code is the mod's own name");
        assertEquals(altar, new ResourceLocation(altar.mcc$modern().getNamespace(), "altar"));
        assertEquals("other:altar", new ResourceLocation("other:altar").mcc$modern().toString());
        assertEquals("magic_l1122:x", UnitIds1122.ownName(UnitIds1122.ownName("magic:x")));
        assertEquals("/assets/magic_l1122/a.png", UnitIds1122.ownPath("/assets/magic/a.png"));
        assertEquals("data/magic_l1122/a", UnitIds1122.ownPath("data/magic/a"));
        String other = "assets/magical/a.png";
        assertSame(other, UnitIds1122.ownPath(other));
    }

    @Test
    void aloneTheModKeepsItsNames() {
        UnitIds1122.use("");
        assertFalse(UnitIds1122.any());
        assertEquals("magic:altar", new ResourceLocation("magic", "altar").mcc$modern().toString());
        assertEquals("magic_l1122:altar", new ResourceLocation("magic_l1122:altar").toString());
    }
}
