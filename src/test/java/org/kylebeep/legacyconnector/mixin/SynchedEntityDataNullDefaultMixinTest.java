package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.Shadow;

/** Mixins do not run in a unit test: this holds the game class to what {@link SynchedEntityDataNullDefaultMixin} stands on. */
class SynchedEntityDataNullDefaultMixinTest {
    @Test
    void theGameStillFailsOnANullDefault() {
        SynchedEntityData.DataItem<String> item = new SynchedEntityData.DataItem<>(new EntityDataAccessor<>(0, null), null);
        assertThrows(NullPointerException.class, item::isSetToDefault, "the game takes a null default itself: the mixin can go");
    }

    @Test
    void theFieldsItReads() throws Exception {
        int shadows = 0;
        for (Field own : SynchedEntityDataNullDefaultMixin.class.getDeclaredFields()) {
            if (!own.isAnnotationPresent(Shadow.class)) continue;
            shadows++;
            assertEquals(own.getType(), SynchedEntityData.DataItem.class.getDeclaredField(own.getName()).getType());
        }
        assertEquals(2, shadows);
    }

    @Test
    void theMixinIsRegistered() throws Exception {
        try (var in = new InputStreamReader(getClass().getResourceAsStream("/legacyconnector.mixins.json"), StandardCharsets.UTF_8)) {
            assertTrue(JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("mixins").toString().contains("\"SynchedEntityDataNullDefaultMixin\""));
        }
    }
}
