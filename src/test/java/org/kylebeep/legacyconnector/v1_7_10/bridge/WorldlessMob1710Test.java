package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.attributes.IAttribute;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** A mob that is in no world yet gets its 1.7.10 view, and with it the attributes only a mod knows. */
class WorldlessMob1710Test {
    private static final IAttribute OWN = new RangedAttribute("test.worldless", -2.0D, -2.0D, 100.0D);

    @BeforeAll
    static void game() {
        GameForTests.living();
    }

    @Test
    void itsOwnAttributesAreRead() throws ReflectiveOperationException {
        var mob = EntityType.ZOMBIE.create(BlocksLevel.of(Map.of()).withWorldData());
        Allocated.set(mob, Entity.class, "level", null);
        var view = assertInstanceOf(EntityLivingBase.class, EntityBridge.wrap(mob));
        var own = view.getAttributeMap().registerAttribute(OWN);
        own.setBaseValue(1.0D);
        EntityBridge.saveAttributes(mob);
        own.setBaseValue(-2.0D);
        EntityBridge.readAttributes(view, mob);
        assertEquals(1.0D, own.getBaseValue());
    }
}
