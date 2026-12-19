package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Forge 36 to 40's {@code EntityViewRenderEvent.FogDensity} (NeoForge has no density event): posted on the game bus before NeoForge's
 * {@code ViewportEvent.RenderFog} reaches other listeners. Cancelled with a density, it sets exponential fog of that density as GL state
 * ({@link GlState1165}): 1.16 render types draw it exactly, the core shaders as the linear fog that looks like it (to {@code 2 / density}, where
 * {@code exp2} fog is about 98% thick); a density of 0 or less means no fog. The fog is measured around the camera (1.16's eye-radial distance).
 * Getters carry the Forge 36 and the later names.
 */
public class FogDensity1165 extends Event implements ICancellableEvent {
    private static boolean installed;

    private final ViewportEvent.RenderFog fog;
    private float density;

    public static synchronized void install() {
        if (installed) return;
        installed = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ViewportEvent.RenderFog.class, FogDensity1165::fromRenderFog);
    }

    public FogDensity1165(ViewportEvent.RenderFog fog, float density) {
        this.fog = fog;
        this.density = density;
    }

    private static void fromRenderFog(ViewportEvent.RenderFog event) {
        FogDensity1165 legacy = new FogDensity1165(event, 0.1F);
        NeoForge.EVENT_BUS.post(legacy);
        if (!legacy.isCanceled()) return;
        // GlState1165 (installed with this event) puts the range into the event at its end
        GlState1165.densityFromEvent(legacy.getDensity());
        event.setFogShape(FogShape.SPHERE);
    }

    public float getDensity() {
        return density;
    }

    public void setDensity(float density) {
        this.density = density;
    }

    public GameRenderer getRenderer() {
        return Minecraft.getInstance().gameRenderer;
    }

    public Camera getInfo() {
        return fog.getCamera();
    }

    public Camera getCamera() {
        return fog.getCamera();
    }

    public double getRenderPartialTicks() {
        return fog.getPartialTick();
    }

    public double getPartialTicks() {
        return fog.getPartialTick();
    }

    public double getPartialTick() {
        return fog.getPartialTick();
    }

    public FogRenderer.FogMode getType() {
        return fog.getMode();
    }

    public FogRenderer.FogMode getMode() {
        return fog.getMode();
    }

    public boolean isCancelable() {
        return true;
    }
}
