package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

class EntityReachTest {
    @Test
    void onlyARaisedRadiusWidensTheSearch() {
        AABB box = new AABB(0, 0, 0, 1, 1, 1);
        assertSame(box, EntityReach.search(box, 2.0D));
        assertEquals(box.inflate(8), EntityReach.search(box, 10.0D));
        assertEquals(box.inflate(62), EntityReach.search(box, 1.0E9D));
    }
}
