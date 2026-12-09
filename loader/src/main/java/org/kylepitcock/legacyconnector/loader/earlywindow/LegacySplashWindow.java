package org.kylepitcock.legacyconnector.loader.earlywindow;

import java.lang.reflect.Field;
import net.neoforged.fml.earlydisplay.ColourScheme;
import net.neoforged.fml.earlydisplay.DisplayWindow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * FML's own early loading window in the colours of the Forge loading screen of 1.7.10 and 1.12.2: a white page, the Mojang logo, the
 * progress bars and the memory bar in red. Chosen in {@code config/fml.toml} with {@code earlyWindowProvider = "legacyconnector"}; the
 * default stays FML's own window.
 *
 * <p>Nothing is drawn here: the window, its logo, bars, memory bar, font, the hand-over to the game and the loading overlay are FML's
 * ({@link DisplayWindow}); only its colour scheme is set. FML picks one of its two schemes (red, or black with the dark Mojang Studios
 * background option); the light one becomes the 1.12.2 page (white, red foreground), the dark one keeps its black page with the red
 * foreground. If setting the colours fails, FML's own colours stay.
 */
public class LegacySplashWindow extends DisplayWindow {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/EarlyWindow");
    public static final String NAME = "legacyconnector";

    private static final int[] PAGE = {255, 255, 255};
    /** Mojang's red (FML's own red scheme's background, the colour of the 1.12.2 logo). */
    private static final int[] RED = {239, 50, 61};
    private static final int[] BLACK = {0, 0, 0};

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Runnable start(String mcVersion, String forgeVersion) {
        recolour();
        return super.start(mcVersion, forgeVersion);
    }

    /**
     * FML's own version adds a read edge with {@code getClass().getModule().addReads(...)}; for this subclass that is another module than the
     * caller's, which Java refuses (IllegalCallerException, the game does not start). Same work, done from this module.
     */
    @Override
    public void updateModuleReads(ModuleLayer layer) {
        Module neoforge = layer.findModule("neoforge").orElseThrow();
        LegacySplashWindow.class.getModule().addReads(neoforge);
        try {
            Class<?> overlay = Class.forName(neoforge, "net.neoforged.neoforge.client.loading.NeoForgeLoadingOverlay");
            java.lang.reflect.Method newInstance = null;
            for (java.lang.reflect.Method m : overlay.getMethods()) {
                if (m.getName().equals("newInstance") && java.lang.reflect.Modifier.isStatic(m.getModifiers())) newInstance = m;
            }
            Field f = DisplayWindow.class.getDeclaredField("loadingOverlay");
            f.setAccessible(true);
            f.set(this, newInstance);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Legacy loading screen: cannot find NeoForge's loading overlay", e);
        }
    }

    /** Sets FML's two colour schemes before its window starts. */
    private static void recolour() {
        try {
            Field background = ColourScheme.class.getDeclaredField("background");
            Field foreground = ColourScheme.class.getDeclaredField("foreground");
            background.setAccessible(true);
            foreground.setAccessible(true);
            background.set(ColourScheme.RED, colour(PAGE));
            foreground.set(ColourScheme.RED, colour(RED));
            background.set(ColourScheme.BLACK, colour(BLACK));
            foreground.set(ColourScheme.BLACK, colour(RED));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("Legacy loading screen colours unavailable, FML's own stay: {}", e.toString());
        }
    }

    private static ColourScheme.Colour colour(int[] rgb) {
        return new ColourScheme.Colour(rgb[0], rgb[1], rgb[2]);
    }
}
