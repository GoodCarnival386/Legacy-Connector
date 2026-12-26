package org.kylebeep.legacyconnector.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyContainerScreen1122;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyScreen1122;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyContainerScreen;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyHostedScreen;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyScreen;

/**
 * Up to 1.12.2 a tooltip was drawn with the depth test off: it covered the screen however far to the front its parts were moved. Now it is drawn at depth
 * 400 with the test on, and what a legacy screen drew nearer (Thaumcraft's aspect icons at 500) showed through every tooltip over it, JEI's too (#721).
 * What a legacy screen has drawn so far no longer counts when a tooltip begins.
 */
public final class TooltipOnTop {
    private TooltipOnTop() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderTooltipEvent.Pre e) -> {
            if (!legacy(Minecraft.getInstance().screen)) return;
            e.getGraphics().flush();
            boolean writes = org.lwjgl.opengl.GL11.glGetBoolean(org.lwjgl.opengl.GL11.GL_DEPTH_WRITEMASK);
            RenderSystem.depthMask(true); // a cleared buffer needs it, and a legacy screen may have left it off
            RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.depthMask(writes);
        });
    }

    private static boolean legacy(Screen s) {
        return s instanceof LegacyContainerScreen || s instanceof LegacyScreen || s instanceof LegacyHostedScreen
                || s instanceof LegacyContainerScreen1122 || s instanceof LegacyScreen1122;
    }
}
