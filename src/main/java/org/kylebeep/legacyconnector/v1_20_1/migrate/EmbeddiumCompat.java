package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;

/** Embeddium 0.3 (1.20.1) code on Embeddium 1.0 (1.21.1), which is no compile dependency of the layer. */
public final class EmbeddiumCompat {
    private EmbeddiumCompat() {}

    /** The pages of {@code new SodiumOptionsGUI(parent)}: the old screen made them in its constructor, the new one is given them. */
    public static List<?> pages(Screen parent) {
        try {
            return (List<?>) Class.forName("org.embeddedt.embeddium.impl.gui.EmbeddiumVideoOptionsScreen", true, EmbeddiumCompat.class.getClassLoader())
                    .getMethod("makePages").invoke(null);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Embeddium could not make its settings pages", e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Embeddium's settings pages are not available", e);
        }
    }
}
