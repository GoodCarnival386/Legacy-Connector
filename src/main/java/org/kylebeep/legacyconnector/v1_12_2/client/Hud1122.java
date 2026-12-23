package org.kylebeep.legacyconnector.v1_12_2.client;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * 1.12.2's HUD elements ({@code GuiIngame.renderHotbar}, {@code renderPlayerStats}, ...) drawn by the modern HUD's own private methods, and
 * HUDs of mods ({@code Minecraft.ingameGUI} replaced by a subclass) drawn in place of the game's, as 1.12.2 did.
 */
public final class Hud1122 {
    private static final Map<String, Optional<Method>> METHODS = new ConcurrentHashMap<>();
    /** HUDs of mods that threw while drawing: the game's HUD is shown again instead of them. */
    private static final Set<GuiIngame> FAILED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** A mod's HUD is drawing: a game HUD drawn now is the one that mod asked for with {@code super.renderGameOverlay}. */
    private static boolean replacing;
    private static boolean gameHudDrawn;

    private Hud1122() {}

    /** Runs one of the HUD's private drawing methods at the current legacy GUI frame; its first {@link GuiGraphics} argument is added here. */
    public static void draw(String method, Object... args) {
        GuiGraphics gui = RenderContext.gui();
        Minecraft mc = Minecraft.getInstance();
        if (gui == null || mc.gui == null || mc.player == null || mc.level == null || mc.gameMode == null) return;
        Optional<Method> found = METHODS.computeIfAbsent(method + "/" + (args.length + 1), k -> find(method, args.length + 1));
        if (found.isEmpty()) return;
        Object[] all = new Object[args.length + 1];
        int next = 0;
        Class<?>[] types = found.get().getParameterTypes();
        for (int i = 0; i < all.length; i++) all[i] = types[i] == GuiGraphics.class ? gui : args[next++];
        try {
            found.get().invoke(mc.gui, all);
        } catch (java.lang.reflect.InvocationTargetException e) {
            RenderErrors1122.report("drawing the HUD (" + method + ")", e.getCause() == null ? e : e.getCause());
        } catch (ReflectiveOperationException | RuntimeException e) {
            RenderErrors1122.report("drawing the HUD (" + method + ")", e);
        }
    }

    /**
     * {@link #draw} for the elements 1.12.2 drew without touching the blending: the modern ones switch it off when they are done, and what a mod's
     * HUD draws after them would lose its transparency.
     */
    public static void drawKeepingBlend(String method, Object... args) {
        var before = new net.neoforged.neoforge.client.GlStateBackup();
        com.mojang.blaze3d.systems.RenderSystem.backupGlState(before);
        draw(method, args);
        if (before.blendEnabled) com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        else com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    static Optional<Method> find(String name, int parameters) {
        for (Method m : Gui.class.getDeclaredMethods()) {
            if (m.isSynthetic() || !m.getName().equals(name) || m.getParameterCount() != parameters) continue;
            if (!java.util.Arrays.asList(m.getParameterTypes()).contains(GuiGraphics.class)) continue;
            try {
                m.setAccessible(true);
                return Optional.of(m);
            } catch (RuntimeException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /** The whole HUD of the game, with its layers and their events ({@code GuiIngame.renderGameOverlay}). */
    public static void drawAll() {
        GuiGraphics gui = RenderContext.gui();
        Minecraft mc = Minecraft.getInstance();
        if (gui == null || mc.gui == null || mc.player == null || mc.level == null) return;
        gameHudDrawn = true;
        mc.gui.render(gui, mc.getTimer());
    }

    /**
     * Draws the HUD a mod put into {@code Minecraft.ingameGUI} when it has a {@code renderGameOverlay} of its own. Returns whether the game's HUD
     * is to be left out: the mod's took its place (and drew the game's within it, if it called super).
     *
     * @param afterwards what still follows a HUD that did not draw the game's (the end of the render tick is posted with the game's HUD)
     */
    static boolean drawReplaced(GuiIngame hud, GuiGraphics graphics, float partial, Runnable afterwards) {
        if (replacing || !replaces(hud)) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui && mc.screen == null) return false; // 1.12.2 did not draw the HUD then either
        mc.gui.leftHeight = 39; // the modern HUD starts each frame so; the rows of hearts and food count up from it
        mc.gui.rightHeight = 39;
        replacing = true;
        gameHudDrawn = false;
        RenderContext.beginGui(graphics);
        try {
            hud.renderGameOverlay(partial);
        } catch (RuntimeException | LinkageError e) {
            FAILED.add(hud);
            RenderErrors1122.report("drawing the HUD " + hud.getClass().getName() + " (the game's HUD is shown instead from now on)", e);
        } finally {
            RenderContext.end();
            replacing = false;
        }
        if (!gameHudDrawn) afterwards.run();
        return true;
    }

    static boolean replaces(GuiIngame hud) {
        return hud != null && hud != GuiIngame.mcc$INSTANCE && OWN.get(hud.getClass()) && !FAILED.contains(hud);
    }

    /** Whether a mod's class below the layer's own HUD classes declares {@code renderGameOverlay(float)}. */
    private static final ClassValue<Boolean> OWN = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
                try {
                    c.getDeclaredMethod("renderGameOverlay", float.class);
                    return true;
                } catch (NoSuchMethodException e) {
                    // the next class up
                }
            }
            return false;
        }
    };
}
