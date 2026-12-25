package org.kylebeep.legacyconnector.v1_20_1.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_20_1.ForgeApiTailClient1201;
import legacyconnector.v1_20_1.net.minecraftforge.client.gui.overlay.GuiOverlayManager;
import legacyconnector.v1_20_1.net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraft.client.DeltaTracker;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.junit.jupiter.api.Test;

/** The five overlays of the camera layer have events of their own, and one can be cancelled without the others. */
class OverlayEvents1201Test {
    private static RenderGuiLayerEvent.Pre pre(ResourceLocation name) {
        return new RenderGuiLayerEvent.Pre(null, DeltaTracker.ONE, name, (g, d) -> {});
    }

    private static RenderGuiLayerEvent.Post post(ResourceLocation name) {
        return new RenderGuiLayerEvent.Post(null, DeltaTracker.ONE, name, (g, d) -> {});
    }

    @Test
    void eachOfTheFiveIsAskedAndOnlyTheCancelledOneIsLeftOut() {
        IEventBus bus = BusBuilder.builder().build();
        OverlayEvents1201.register(bus);
        List<String> seen = new ArrayList<>();
        bus.addListener((RenderGuiLayerEvent.Pre e) -> {
            var overlay = ForgeApiTailClient1201.layerOverlay(e);
            if (e.getName().equals(VanillaGuiLayers.CAMERA_OVERLAYS)) return;
            seen.add("pre " + overlay.id().getPath());
            if (overlay == VanillaGuiOverlay.VIGNETTE.type()) e.setCanceled(true);
        });
        bus.addListener((RenderGuiLayerEvent.Post e) -> {
            if (!e.getName().equals(VanillaGuiLayers.CAMERA_OVERLAYS)) seen.add("post " + ForgeApiTailClient1201.layerOverlay(e).id().getPath());
        });

        assertFalse(bus.post(pre(VanillaGuiLayers.CAMERA_OVERLAYS)).isCanceled(), "the layer is drawn for the other four");
        assertEquals(List.of("pre vignette", "pre spyglass", "pre helmet", "pre frostbite", "pre portal"), seen);
        assertTrue(OverlayEvents1201.cancelled(VanillaGuiOverlay.VIGNETTE));
        assertFalse(OverlayEvents1201.cancelled(VanillaGuiOverlay.HELMET));
        seen.clear();
        bus.post(post(VanillaGuiLayers.CAMERA_OVERLAYS));
        assertEquals(List.of("post spyglass", "post helmet", "post frostbite", "post portal"), seen, "no Post for a cancelled one, as in Forge");
        assertFalse(OverlayEvents1201.cancelled(VanillaGuiOverlay.VIGNETTE), "asked again next frame");
    }

    @Test
    void anotherLayerHasOnlyItsOwnEvent() {
        IEventBus bus = BusBuilder.builder().build();
        OverlayEvents1201.register(bus);
        List<ResourceLocation> seen = new ArrayList<>();
        bus.addListener((RenderGuiLayerEvent.Pre e) -> seen.add(e.getName()));
        bus.post(pre(VanillaGuiLayers.FOOD_LEVEL));
        assertEquals(List.of(VanillaGuiLayers.FOOD_LEVEL), seen);
    }

    @Test
    void overlaysHaveForgesIdsAndAreFoundByBothNames() {
        assertEquals(ResourceLocation.withDefaultNamespace("mount_health"), VanillaGuiOverlay.MOUNT_HEALTH.id());
        assertEquals(VanillaGuiLayers.VEHICLE_HEALTH, VanillaGuiOverlay.MOUNT_HEALTH.mcc$layer());
        assertSame(VanillaGuiOverlay.MOUNT_HEALTH.type(), GuiOverlayManager.findOverlay(VanillaGuiLayers.VEHICLE_HEALTH));
        assertSame(VanillaGuiOverlay.MOUNT_HEALTH.type(), GuiOverlayManager.findOverlay(ResourceLocation.withDefaultNamespace("mount_health")));
        assertSame(VanillaGuiOverlay.MOUNT_HEALTH.type(), ForgeApiTailClient1201.layerOverlay(pre(VanillaGuiLayers.VEHICLE_HEALTH)));
        assertNull(VanillaGuiOverlay.mcc$byEvent(VanillaGuiLayers.CAMERA_OVERLAYS), "the shared layer is none of its five");
        assertNotSame(VanillaGuiOverlay.FROSTBITE.type().overlay(), VanillaGuiOverlay.PLAYER_LIST.type().overlay(), "mods compare the renderers");
    }
}
