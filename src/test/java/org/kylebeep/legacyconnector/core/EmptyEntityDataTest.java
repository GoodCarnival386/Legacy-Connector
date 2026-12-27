package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Optional;
import net.minecraft.network.syncher.EntityDataSerializers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** An optional entity data value defined with null starts empty, as 1.21.1 compares with its default; other values are left alone. */
class EmptyEntityDataTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void anOptionalDefinedWithNullStartsEmpty() {
        assertEquals(Optional.empty(), EntityDataGuard.defaultValue(EntityDataSerializers.OPTIONAL_UUID, null));
        assertNull(EntityDataGuard.defaultValue(EntityDataSerializers.STRING, null));
        assertEquals("a", EntityDataGuard.defaultValue(EntityDataSerializers.STRING, "a"));
    }
}
