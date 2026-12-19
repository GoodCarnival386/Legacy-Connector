package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.junit.jupiter.api.Test;

/** Forge's {@code Screen.tooltipFont}, looked up by name (ATM8 client run 26: a class initializer failed the world start), has a stand-in field. */
class ReflectedFields1165Test {
    @Test
    void screenTooltipFontHasAStandIn() {
        assertNotNull(ReflectedFields1165.standIn(Screen.class, "tooltipFont"));
        assertNotNull(ReflectedFields1165.standIn(TitleScreen.class, "tooltipFont"), "subclasses count");
        assertNull(ReflectedFields1165.standIn(Object.class, "tooltipFont"), "only on screens");
        // no client here: reads as no font, and a write changes nothing
        var field = ReflectedFields1165.standIn(Screen.class, "tooltipFont");
        assertNull(ReflectedFields1165.get(field, null));
        assertDoesNotThrow(() -> ReflectedFields1165.set(field, null, null));
    }

    /** 1.16's {@code FlatGenerationSettings.STRUCTURE_FEATURES} by reflection (issue 659: a class initializer failed the register handler). */
    @Test
    void flatStructureFeaturesReadsAsTheLayersMap() {
        Class<?> flat = net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings.class;
        var field = org.kylepitcock.legacyconnector.v1_20_1.migrate.Round7Compat.findField(flat, "STRUCTURE_FEATURES");
        assertSame(ReflectedFields1165.class, field.getDeclaringClass());
        assertSame(org.kylepitcock.legacyconnector.v1_16_5.world.Structures1165.flatStructureFeatures(), ReflectedFields1165.get(field, null));
        assertNull(ReflectedFields1165.standIn(Object.class, "STRUCTURE_FEATURES"), "only on the superflat settings");
    }
}
