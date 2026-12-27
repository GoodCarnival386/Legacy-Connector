package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.Allocated;

/** A dying spider turns right over, other mobs onto their side. */
class RenderSpider1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aDyingSpiderEndsOnItsBack() throws ReflectiveOperationException {
        assertEquals(180.0F, Allocated.of(RenderSpider.class).getDeathMaxRotation((EntityLivingBase) null));
    }
}
