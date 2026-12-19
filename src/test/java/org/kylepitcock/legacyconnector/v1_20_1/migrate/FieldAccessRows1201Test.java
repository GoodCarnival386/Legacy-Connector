package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.transform.ForwardStage;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.ReflectedFields1165;

/**
 * A 1.16 field 1.21.1 no longer has, looked up by name, answers as a direct read of it does: through the helper of its access row (survey r29's
 * reflection audit: Quark's {@code PotionBrewing.POTION_MIXES} in a class initializer, Sophisticated Backpacks' {@code SpawnEggItem.color1}).
 */
class FieldAccessRows1201Test {
    @Test
    void stagesAreTheLoadersForwardStages() {
        assertEquals(ForwardStage.ALL.stream().map(s -> s.dir() + "|" + s.helperPackage().replace('/', '.')).toList(),
                FieldAccessRows1201.STAGES.stream().map(s -> s[0] + "|" + s[1]).toList());
    }

    @Test
    void everyAccessRowNamesAnExistingHelper() {
        int checked = 0;
        List<String> missing = new java.util.ArrayList<>();
        for (var e : FieldAccessRows1201.rows().entrySet()) {
            var row = e.getValue();
            if (row.getter() != null) {
                if (FieldAccessRows1201.helper(row.owner(), row.getterClass(), row.getter(), row.getterDesc(), 0) == null)
                    missing.add("get " + e.getKey() + " -> " + row.getterClass() + "." + row.getter() + " " + row.getterDesc());
                checked++;
            }
            if (row.setter() != null && FieldAccessRows1201.helper(row.owner(), row.setterClass(), row.setter(), row.setterDesc(), 1) == null)
                missing.add("set " + e.getKey() + " -> " + row.setterClass() + "." + row.setter() + " " + row.setterDesc());
        }
        assertEquals(List.of(), missing);
        assertTrue(checked > 10, "rows read: " + checked);
    }

    @Test
    void staticFieldReadsAsItsHelper() throws Throwable {
        Class<?> brewing = net.minecraft.world.item.alchemy.PotionBrewing.class;
        var field = Round7Compat.findField(brewing, "POTION_MIXES");
        assertSame(ReflectedFields1165.class, field.getDeclaringClass());
        assertSame(LegacyBrewing.potionMixes(), ReflectedFields1165.get(field, null));
        // Quark: lookup().unreflectGetter(field).asType(()List)
        var handle = ReflectedFields1165.unreflectGetter(java.lang.invoke.MethodHandles.lookup(), field)
                .asType(java.lang.invoke.MethodType.methodType(List.class));
        assertSame(LegacyBrewing.potionMixes(), (List<?>) handle.invokeExact());
    }

    @Test
    void instanceFieldTakesItsObject() {
        var accessor = FieldAccessRows1201.find(net.minecraft.world.item.SpawnEggItem.class, "color1");
        assertNotNull(accessor);
        assertTrue(accessor.instance());
        var trident = FieldAccessRows1201.find(net.minecraft.world.entity.projectile.ThrownTrident.class, "tridentItem");
        assertNotNull(trident);
        assertTrue(trident.instance());
    }

    @Test
    void onlyFieldsWithARow() {
        assertNull(FieldAccessRows1201.find(net.minecraft.world.item.SpawnEggItem.class, "noSuchField"));
        assertNull(ReflectedFields1165.standIn(Object.class, "color1"));
        assertFalse(FieldAccessRows1201.find(net.minecraft.world.item.alchemy.PotionBrewing.class, "POTION_MIXES").instance());
    }
}
