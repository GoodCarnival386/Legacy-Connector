package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.ArrayList;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.client.gui.ScaledResolution;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.RenderGameOverlayEvent;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The 1.7.10 HUD events: {@code ElementType.ALL} around the whole HUD and the per-element types around their vanilla GUI
 * layers; legacy overlays draw in the Post events through the emulated GL state.
 */
public final class HudEvents1710 {
    private static final Map<ResourceLocation, ElementType> LAYERS = Map.ofEntries(
            Map.entry(VanillaGuiLayers.CROSSHAIR, ElementType.CROSSHAIRS),
            Map.entry(VanillaGuiLayers.HOTBAR, ElementType.HOTBAR),
            Map.entry(VanillaGuiLayers.PLAYER_HEALTH, ElementType.HEALTH),
            Map.entry(VanillaGuiLayers.ARMOR_LEVEL, ElementType.ARMOR),
            Map.entry(VanillaGuiLayers.FOOD_LEVEL, ElementType.FOOD),
            Map.entry(VanillaGuiLayers.AIR_LEVEL, ElementType.AIR),
            Map.entry(VanillaGuiLayers.EXPERIENCE_BAR, ElementType.EXPERIENCE),
            Map.entry(VanillaGuiLayers.VEHICLE_HEALTH, ElementType.HEALTHMOUNT),
            Map.entry(VanillaGuiLayers.JUMP_METER, ElementType.JUMPBAR),
            Map.entry(VanillaGuiLayers.BOSS_OVERLAY, ElementType.BOSSHEALTH),
            Map.entry(VanillaGuiLayers.CHAT, ElementType.CHAT),
            Map.entry(VanillaGuiLayers.TAB_LIST, ElementType.PLAYER_LIST),
            Map.entry(VanillaGuiLayers.DEBUG_OVERLAY, ElementType.DEBUG),
            Map.entry(VanillaGuiLayers.CAMERA_OVERLAYS, ElementType.HELMET));

    private HudEvents1710() {}

    private static final Map<String, Integer> HUD_FAILURES = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean renderTickEndPosted;

    public static void register() {
        registerLayers();
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, (net.neoforged.neoforge.client.event.RenderFrameEvent.Pre e) -> {
            renderTickEndPosted = false;
            org.kylebeep.legacyconnector.v1_7_10.bridge.EventBridge1710.renderTickStart(
                    e.getPartialTick().getGameTimeDeltaPartialTick(false));
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Pre e) -> {
            // GuiIngameForge started every frame with the rows above the hotbar at 39; handlers that draw their own rows add to them.
            legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.left_height = 39;
            legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.right_height = 39;
            if (wants(RenderGameOverlayEvent.Pre.class)) post(e.getGuiGraphics(), e.getPartialTick().getGameTimeDeltaPartialTick(false), ElementType.ALL, false);
        });
        // 1.7.10 posted RenderTickEvent END and the ALL overlay after the whole HUD: lowest priority and a raised depth keep legacy
        // overlays (ChromatiCraft's progress cards, Thaumcraft's warp text) above the HUD of modern mods (minimaps draw at a raised z).
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (RenderGuiEvent.Post e) -> {
            e.getGuiGraphics().pose().pushPose();
            e.getGuiGraphics().pose().translate(0, 0, LEGACY_OVERLAY_Z);
            try {
                postEnd(e);
            } finally {
                e.getGuiGraphics().pose().popPose();
            }
        });
        // FML ended the render tick after the open screen was drawn: what a mod draws from it lies over the screen (Thaumcraft shows the aspects of the item
        // under the mouse this way, and they were behind the inventory, #721)
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (net.neoforged.neoforge.client.event.ScreenEvent.Render.Post e) -> {
            if (!renderTickEndPosted && e.getScreen() == net.minecraft.client.Minecraft.getInstance().screen) postTickEnd(e.getGuiGraphics(), e.getPartialTick());
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderFrameEvent.Post e) -> {
            if (!renderTickEndPosted) {
                renderTickEndPosted = true;
                org.kylebeep.legacyconnector.v1_7_10.bridge.EventBridge1710.renderTickEndNoGui(
                        e.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
    }

    /** Depth of the legacy end-of-HUD overlays: above modern HUD layers (minimaps translate to 100-300), below screens (which clear depth). */
    private static final float LEGACY_OVERLAY_Z = 400.0F;

    /** The end of the render tick, as part of the frame's last drawing (the HUD, or the open screen). */
    private static void postTickEnd(GuiGraphics graphics, float partial) {
        renderTickEndPosted = true;
        org.kylebeep.legacyconnector.v1_7_10.bridge.EventBridge1710.renderTick(legacyconnector.v1_7_10.cpw.mods.fml.common.gameevent.TickEvent.Phase.END, partial, graphics);
    }

    private static void postEnd(RenderGuiEvent.Post e) {
        {
            // with a screen open it comes after that screen
            if (net.minecraft.client.Minecraft.getInstance().screen == null) postTickEnd(e.getGuiGraphics(), e.getPartialTick().getGameTimeDeltaPartialTick(false));
            float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
            if (wants(RenderGameOverlayEvent.Text.class)) post(e.getGuiGraphics(), partial, ElementType.TEXT, false);
            if (wants(RenderGameOverlayEvent.Post.class)) post(e.getGuiGraphics(), partial, ElementType.ALL, true);
        }
    }

    /**
     * A Pre listener may leave the GL matrix pushed and moved until its Post call: the element is drawn through it (Advanced Lightsabers raises
     * the experience bar by 6 to put its force bar under it). The legacy matrix ends with the event here, so the move is carried over to the
     * modern layer's pose and taken back when the layer is done.
     */
    private static org.joml.Matrix4f preTransform;
    /** The move of the experience element, also for the level number (a layer of its own now). */
    private static org.joml.Matrix4f experienceTransform;
    private static ResourceLocation transformed;

    private static void registerLayers() {
        // lowest priority: a layer another listener cancels gets no Post, which would leave the pose pushed
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (RenderGuiLayerEvent.Pre e) -> {
            ElementType type = LAYERS.get(e.getName());
            org.joml.Matrix4f move = null;
            if (type != null && wants(RenderGameOverlayEvent.Pre.class) && drawnForMode(type)) {
                preTransform = null;
                if (postWithRows(e.getGuiGraphics(), e.getPartialTick().getGameTimeDeltaPartialTick(false), type, false)) {
                    e.setCanceled(true);
                    return;
                }
                move = preTransform;
                if (type == ElementType.EXPERIENCE) experienceTransform = move;
            } else if (VanillaGuiLayers.EXPERIENCE_LEVEL.equals(e.getName())) {
                move = experienceTransform;
            }
            if (move != null) {
                e.getGuiGraphics().pose().pushPose();
                e.getGuiGraphics().pose().mulPose(move);
                transformed = e.getName();
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Post e) -> {
            if (e.getName().equals(transformed)) {
                e.getGuiGraphics().pose().popPose();
                transformed = null;
            }
            ElementType type = LAYERS.get(e.getName());
            if (type != null && drawnForMode(type)) advanceStack(type);
            if (type != null && wants(RenderGameOverlayEvent.Post.class) && drawnForMode(type)) postWithRows(e.getGuiGraphics(), e.getPartialTick().getGameTimeDeltaPartialTick(false), type, true);
        });
    }

    /**
     * 1.7.10's GuiIngameForge drew the status rows (health, armour, food, air) BEFORE the hotbar, so a handler of the HOTBAR event saw
     * {@code left_height}/{@code right_height} already raised by them; the modern hotbar layer comes first. a hero mod's charge bars sit
     * {@code height - left_height} above the hotbar and landed on the experience bar and the slots. The rows are counted in for the HOTBAR event and
     * taken out again, the modern layers count them as they draw.
     */
    private static boolean postWithRows(GuiGraphics graphics, float partial, ElementType type, boolean after) {
        if (type != ElementType.HOTBAR) return post(graphics, partial, type, after);
        int left = legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.left_height;
        int right = legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.right_height;
        try {
            for (ElementType row : new ElementType[] {ElementType.HEALTH, ElementType.ARMOR, ElementType.FOOD, ElementType.HEALTHMOUNT, ElementType.AIR}) {
                if (drawnForMode(row)) advanceStack(row);
            }
            return post(graphics, partial, type, after);
        } finally {
            legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.left_height = left;
            legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.right_height = right;
        }
    }

    /**
     * GuiIngameForge raised {@code left_height}/{@code right_height} by the room each status row took before it posted that
     * row's Post event, and overlays stacked their own rows above the vanilla ones from them (Fisk's Heroes' armour protection
     * bar, Tinkers' Construct's hearts). The modern layers do not track it, so the rows are counted here.
     */
    private static void advanceStack(ElementType type) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        switch (type) {
            case HEALTH -> legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.left_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.health(player);
            case ARMOR -> legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.left_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.ARMOR; // also without armour on, as renderArmor
            case FOOD -> legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.right_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.food(player);
            case HEALTHMOUNT -> legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.right_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.mountHealth(player);
            case AIR -> legacyconnector.v1_7_10.net.minecraftforge.client.GuiIngameForge.right_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.air(player);
            default -> {
            }
        }
    }

    /**
     * 1.7.10's GuiIngameForge only posted the survival elements (health, armour, food, air) when the HUD was drawn for the
     * game mode, and the experience bar in survival and adventure. The modern layers run in every mode and skip their drawing
     * themselves, so without this a handler that replaces the hearts (Tinkers' Construct) draws them in creative.
     */
    private static boolean drawnForMode(ElementType type) {
        var gameMode = Minecraft.getInstance().gameMode;
        if (gameMode == null) return true;
        return switch (type) {
            case HEALTH, ARMOR, FOOD, AIR -> gameMode.canHurtPlayer();
            case EXPERIENCE -> gameMode.hasExperience();
            default -> true;
        };
    }

    /**
     * Whether a legacy listener receives events of this kind (the bus counts listeners of superclasses, RenderGameOverlayEvent
     * itself, too): an overlay kind nobody listens to is neither built nor posted, each frame and HUD element. None while the HUD is hidden.
     */
    static boolean wants(Class<? extends RenderGameOverlayEvent> kind) {
        return org.kylebeep.legacyconnector.core.client.HudShown.now() && MinecraftForge.EVENT_BUS.mcc$hasListeners(kind);
    }

    /**
     * GuiIngameForge bound {@code textures/gui/icons.png} before it posted the Pre event of each element it drew from that sheet, and
     * handlers that replace an element draw from whatever is bound: Tinkers' Construct's hearts drew from the last texture of the frame
     * (white and blue hearts) because nothing had bound the sheet.
     */
    private static boolean fromIcons(ElementType type) {
        return switch (type) {
            case HEALTH, ARMOR, FOOD, AIR, EXPERIENCE, CROSSHAIRS, HEALTHMOUNT, JUMPBAR, BOSSHEALTH -> true;
            default -> false;
        };
    }

    private static void bindIcons() {
        try {
            legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(legacyconnector.v1_7_10.net.minecraft.client.gui.Gui.icons);
        } catch (RuntimeException | LinkageError e) {
            // no sheet: the handler draws from what is bound, as before
        }
    }

    /** Posts one overlay event; returns whether a Pre listener cancelled it. */
    /** GuiIngameForge.renderHelmet for an item of the layer: drawn with blending on, not while the HUD is hidden. */
    static void helmetOverlay(net.minecraft.world.item.ItemStack worn, GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!org.kylebeep.legacyconnector.core.client.HudShown.now()) return;
        var stack = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(worn);
        if (stack == null || stack.getItem() == null) return;
        var legacy = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft();
        var window = mc.getWindow();
        int mouseX = (int) (mc.mouseHandler.xpos() * window.getGuiScaledWidth() / Math.max(1, window.getScreenWidth()));
        int mouseY = (int) (mc.mouseHandler.ypos() * window.getGuiScaledHeight() / Math.max(1, window.getScreenHeight()));
        RenderContext.beginGui(graphics);
        try {
            legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glEnable(legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.GL_BLEND);
            legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glBlendFunc(770, 771);
            stack.getItem().renderHelmetOverlay(stack, legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$thePlayer(legacy),
                    new ScaledResolution(legacy, window.getWidth(), window.getHeight()), partial, mc.screen != null, mouseX, mouseY);
        } catch (RuntimeException | LinkageError ex) {
            org.kylebeep.legacyconnector.core.degraded.Ledgers.swallowed("1.7.10 helmet overlay", null, ex);
            if (HUD_FAILURES.merge("helmet " + ex, 1, Integer::sum) == 1) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Hud").warn("The helmet overlay of {} failed (reported once per kind of failure): {}",
                        stack.getItem().getClass().getName(), ex.toString());
            }
        } finally {
            RenderContext.end();
        }
    }

    private static boolean post(GuiGraphics graphics, float partial, ElementType type, boolean after) {
        Minecraft mc = Minecraft.getInstance();
        var window = mc.getWindow();
        int mouseX = (int) (mc.mouseHandler.xpos() * window.getGuiScaledWidth() / Math.max(1, window.getScreenWidth()));
        int mouseY = (int) (mc.mouseHandler.ypos() * window.getGuiScaledHeight() / Math.max(1, window.getScreenHeight()));
        RenderGameOverlayEvent root = new RenderGameOverlayEvent(partial, new ScaledResolution(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft(),
                window.getWidth(), window.getHeight()), mouseX, mouseY);
        RenderContext.beginGui(graphics);
        try {
            if (type == ElementType.TEXT && !after) {
                return MinecraftForge.EVENT_BUS.post(new RenderGameOverlayEvent.Text(root, new ArrayList<>(), new ArrayList<>()));
            }
            if (after) {
                // GuiIngameForge drew these elements from icons.png and posted Post with it still bound (the experience bar's level text left the font)
                if (fromIcons(type) && type != ElementType.EXPERIENCE) bindIcons();
                MinecraftForge.EVENT_BUS.post(new RenderGameOverlayEvent.Post(root, type));
                return false;
            }
            org.joml.Matrix4f start = new org.joml.Matrix4f(graphics.pose().last().pose());
            if (fromIcons(type)) bindIcons();
            boolean canceled = MinecraftForge.EVENT_BUS.post(new RenderGameOverlayEvent.Pre(root, type));
            // a handler that set a projection of its own (a minimap's framebuffer pass) still has it here: its depth is no move of the element
            org.joml.Matrix4f now = RenderContext.modernPose();
            if (!canceled && type != ElementType.ALL && !start.equals(now, 1.0e-4f)) preTransform = start.invert().mul(now);
            return canceled;
        } catch (RuntimeException | LinkageError ex) {
            org.kylebeep.legacyconnector.core.degraded.Ledgers.swallowed("1.7.10 HUD overlay handler", null, ex);
            if (HUD_FAILURES.merge(ex.toString(), 1, Integer::sum) == 1) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Hud").warn("A HUD overlay handler failed (reported once per kind of failure): {}", ex.toString());
            }
            return false;
        } finally {
            RenderContext.end();
        }
    }
}
