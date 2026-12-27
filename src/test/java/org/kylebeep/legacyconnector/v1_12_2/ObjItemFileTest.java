package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;
import org.junit.jupiter.api.Test;

class ObjItemFileTest {
    @Test
    void theBlockFolderWinsAsForgePutItInFront() {
        Set<String> files = Set.of("assets/a/models/item/models/motor.obj", "assets/a/models/block/models/motor.obj", "assets/a/models/item/staff.obj");
        assertEquals("block/models/motor.obj", Assets1122.objFile("a", "models/motor.obj", files::contains));
        assertEquals("item/staff.obj", Assets1122.objFile("a", "staff.obj", files::contains));
        assertNull(Assets1122.objFile("a", "gone.obj", files::contains));
    }
}
