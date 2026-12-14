package org.kylepitcock.legacyconnector.v1_18_2.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Posts Forge 1.18.2's HUD events ({@link RenderGameOverlay1182}) from NeoForge's: the whole HUD ({@code ALL}) around {@code RenderGuiEvent}, the
 * vanilla elements' layer events and {@code PLAYER_LIST}/{@code DEBUG} around the matching GUI layers, {@code TEXT}, {@code CHAT} and
 * {@code BOSSINFO} from the customize events. A cancelled 1.18.2 pre event cancels NeoForge's.
 */
public final class GuiEvents1182 {
    private GuiEvents1182() {}

    public static void install(IEventBus layerBus) {
        layerBus.addListener(OverlayRegistry1182::registerLayers);
        NeoForge.EVENT_BUS.addListener(GuiEvents1182::onGuiPre);
        NeoForge.EVENT_BUS.addListener(GuiEvents1182::onGuiPost);
        NeoForge.EVENT_BUS.addListener(GuiEvents1182::onLayerPre);
        NeoForge.EVENT_BUS.addListener(GuiEvents1182::onLayerPost);
        NeoForge.EVENT_BUS.addListener(GuiEvents1182::onDebugText);
        NeoForge.EVENT_BUS.addListener(GuiEvents1182::onChat);
        NeoForge.EVENT_BUS.addListener(GuiEvents1182::onBoss);
    }

    private static float partial(net.minecraft.client.DeltaTracker delta) {
        return delta.getGameTimeDeltaPartialTick(false);
    }

    private static void onGuiPre(RenderGuiEvent.Pre e) {
        var pre = new RenderGameOverlay1182.Pre(e.getGuiGraphics().pose(), partial(e.getPartialTick()), Minecraft.getInstance().getWindow(), RenderGameOverlay1182.ElementType.ALL);
        if (NeoForge.EVENT_BUS.post(pre).isCanceled()) e.setCanceled(true);
    }

    private static void onGuiPost(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        float partial = partial(e.getPartialTick());
        // Forge 40 posted the text event on every frame and drew what mods added; with the debug screen open NeoForge's own event carries the lists
        if (!mc.getDebugOverlay().showDebugScreen() && !mc.options.hideGui) {
            var text = new RenderGameOverlay1182.Text(e.getGuiGraphics().pose(), partial, mc.getWindow(), new ArrayList<>(), new ArrayList<>());
            if (!NeoForge.EVENT_BUS.post(text).isCanceled()) drawText(e.getGuiGraphics(), mc.font, text.getLeft(), text.getRight());
        }
        NeoForge.EVENT_BUS.post(new RenderGameOverlay1182.Post(e.getGuiGraphics().pose(), partial, mc.getWindow(), RenderGameOverlay1182.ElementType.ALL));
    }

    /** Forge 40's HUD text: left lines from the top left, right lines right-aligned, each on a translucent background. */
    private static void drawText(GuiGraphics g, Font font, List<String> left, List<String> right) {
        int top = 2;
        for (String msg : left) {
            if (msg == null) continue;
            g.fill(1, top - 1, 2 + font.width(msg) + 1, top + font.lineHeight - 1, -1873784752);
            g.drawString(font, msg, 2, top, 14737632, false);
            top += font.lineHeight;
        }
        top = 2;
        int width = g.guiWidth();
        for (String msg : right) {
            if (msg == null) continue;
            int w = font.width(msg);
            int left2 = width - 2 - w;
            g.fill(left2 - 1, top - 1, left2 + w + 1, top + font.lineHeight - 1, -1873784752);
            g.drawString(font, msg, left2, top, 14737632, false);
            top += font.lineHeight;
        }
    }

    private static RenderGameOverlay1182.ElementType typeOf(ResourceLocation layer) {
        if (layer.equals(VanillaGuiLayers.TAB_LIST)) return RenderGameOverlay1182.ElementType.PLAYER_LIST;
        if (layer.equals(VanillaGuiLayers.DEBUG_OVERLAY)) return RenderGameOverlay1182.ElementType.DEBUG;
        return null;
    }

    private static void onLayerPre(RenderGuiLayerEvent.Pre e) {
        ResourceLocation layer = e.getName();
        if (OverlayRegistry1182.disabled(layer)) {
            e.setCanceled(true);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = partial(e.getPartialTick());
        IIngameOverlay1182 element = ForgeIngameGui1182.elementOf(layer);
        if (element != null && NeoForge.EVENT_BUS.post(new RenderGameOverlay1182.PreLayer(e.getGuiGraphics().pose(), partial, mc.getWindow(), element)).isCanceled()) {
            e.setCanceled(true);
            return;
        }
        RenderGameOverlay1182.ElementType type = typeOf(layer);
        if (type != null && NeoForge.EVENT_BUS.post(new RenderGameOverlay1182.Pre(e.getGuiGraphics().pose(), partial, mc.getWindow(), type)).isCanceled()) e.setCanceled(true);
    }

    private static void onLayerPost(RenderGuiLayerEvent.Post e) {
        ResourceLocation layer = e.getName();
        Minecraft mc = Minecraft.getInstance();
        float partial = partial(e.getPartialTick());
        RenderGameOverlay1182.ElementType type = typeOf(layer);
        if (type != null) NeoForge.EVENT_BUS.post(new RenderGameOverlay1182.Post(e.getGuiGraphics().pose(), partial, mc.getWindow(), type));
        IIngameOverlay1182 element = ForgeIngameGui1182.elementOf(layer);
        if (element != null) NeoForge.EVENT_BUS.post(new RenderGameOverlay1182.PostLayer(e.getGuiGraphics().pose(), partial, mc.getWindow(), element));
    }

    private static void onDebugText(CustomizeGuiOverlayEvent.DebugText e) {
        ArrayList<String> left = new ArrayList<>(e.getLeft());
        ArrayList<String> right = new ArrayList<>(e.getRight());
        var text = new RenderGameOverlay1182.Text(e.getGuiGraphics().pose(), partial(e.getPartialTick()), e.getWindow(), left, right);
        NeoForge.EVENT_BUS.post(text);
        e.getLeft().clear();
        e.getRight().clear();
        if (!text.isCanceled()) {
            e.getLeft().addAll(left);
            e.getRight().addAll(right);
        }
    }

    private static void onChat(CustomizeGuiOverlayEvent.Chat e) {
        var chat = new RenderGameOverlay1182.Chat(e.getGuiGraphics().pose(), partial(e.getPartialTick()), e.getWindow(), e.getPosX(), e.getPosY());
        NeoForge.EVENT_BUS.post(chat);
        e.setPosX(chat.getPosX());
        e.setPosY(chat.getPosY());
    }

    private static void onBoss(CustomizeGuiOverlayEvent.BossEventProgress e) {
        var boss = new RenderGameOverlay1182.BossInfo(e.getGuiGraphics().pose(), partial(e.getPartialTick()), e.getWindow(), e.getBossEvent(), e.getX(), e.getY(), e.getIncrement());
        if (NeoForge.EVENT_BUS.post(boss).isCanceled()) e.setCanceled(true);
        e.setIncrement(boss.getIncrement());
    }
}
