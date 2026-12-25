package org.kylebeep.legacyconnector.v1_20_1.client;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_20_1.net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.kylebeep.legacyconnector.core.client.HudShown;

/**
 * The overlay events of the vignette, the spyglass, what a helmet shows, the frost and the portal. Forge 1.20.1 posted a Pre and a Post for each of them, every
 * frame, drawn or not ({@code ForgeGui.render}: Pre, and unless it is cancelled the overlay and Post). They are one layer in 1.21.1, with one pair of events:
 * a mod asking for the spyglass never got its event, and a mod that cancelled the vignette took the pumpkin away too. Each gets an event under Forge's id
 * around the layer, and {@code GuiCameraOverlays1201Mixin} leaves out what was cancelled. All five Pre come before the first of them is drawn, and all Post after
 * the last (Forge's came in turn).
 */
public final class OverlayEvents1201 {
    private static final List<VanillaGuiOverlay> PARTS =
            List.of(VanillaGuiOverlay.VIGNETTE, VanillaGuiOverlay.SPYGLASS, VanillaGuiOverlay.HELMET, VanillaGuiOverlay.FROSTBITE, VanillaGuiOverlay.PORTAL);
    /** What a mod cancelled in this frame (render thread). */
    private static final Set<VanillaGuiOverlay> CANCELLED = EnumSet.noneOf(VanillaGuiOverlay.class);

    private OverlayEvents1201() {}

    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, (RenderGuiLayerEvent.Pre e) -> pre(bus, e));
        bus.addListener(EventPriority.HIGHEST, (RenderGuiLayerEvent.Post e) -> post(bus, e));
    }

    static void pre(IEventBus bus, RenderGuiLayerEvent.Pre e) {
        if (!e.getName().equals(VanillaGuiLayers.CAMERA_OVERLAYS)) return;
        CANCELLED.clear();
        if (!HudShown.now()) return;
        for (VanillaGuiOverlay part : PARTS) {
            if (bus.post(new RenderGuiLayerEvent.Pre(e.getGuiGraphics(), e.getPartialTick(), part.id(), e.getLayer())).isCanceled()) CANCELLED.add(part);
        }
    }

    static void post(IEventBus bus, RenderGuiLayerEvent.Post e) {
        if (!e.getName().equals(VanillaGuiLayers.CAMERA_OVERLAYS) || !HudShown.now()) return;
        for (VanillaGuiOverlay part : PARTS) {
            if (!CANCELLED.contains(part)) bus.post(new RenderGuiLayerEvent.Post(e.getGuiGraphics(), e.getPartialTick(), part.id(), e.getLayer()));
        }
        CANCELLED.clear();
    }

    /** Whether a mod cancelled this part of the camera layer in the frame being drawn. */
    public static boolean cancelled(VanillaGuiOverlay part) {
        return !CANCELLED.isEmpty() && CANCELLED.contains(part);
    }
}
