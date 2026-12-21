package org.kylepitcock.legacyconnector.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

/**
 * Terrain for a second view of the world that legacy code draws itself: the far end of a portal drawn inside the portal's stencil
 * (iChunUtil's world portals, used by Portal Gun), a mirror, a camera screen. Such code calls the chunk passes of a world renderer of its
 * own (a 1.12 {@code RenderGlobal} subclass: {@code setupTerrain}, then {@code renderBlockLayer} per layer; 1.7.10's {@code sortAndRender})
 * after loading its own camera into the GL matrices. The chunks belong to the modern level renderer, so each pass draws that layer's
 * sections with the legacy camera: the model-view and projection the legacy code holds now, seen from the view entity's position.
 *
 * <p>Only sections the frame's own camera found visible are drawn (the vanilla and Sodium visibility lists), so a view facing away from
 * the player can lack terrain outside the player's view. The game's own world renderer instance never comes here: the modern renderer
 * has drawn its passes already.
 */
public final class SecondWorldView {
    /** Block layers in 1.12's order ({@code BlockRenderLayer}): solid, cutout mipped, cutout, translucent. */
    public static final int SOLID = 0, CUTOUT_MIPPED = 1, CUTOUT = 2, TRANSLUCENT = 3;

    private static boolean drawing;
    private static boolean failureLogged;

    private SecondWorldView() {}

    /**
     * Draws one block layer of the client level as seen by {@code camera} (its position interpolated by {@code partialTicks}) under the
     * legacy matrices. Returns the number of layers drawn (0 when there is nothing to draw with: no level, another world, no legacy frame).
     */
    public static int drawLayer(int layer, Entity camera, double partialTicks) {
        if (!RenderSystem.isOnRenderThread() || drawing || camera == null) return 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.levelRenderer == null || camera.level() != mc.level) return 0;
        RenderType type = switch (layer) {
            case SOLID -> RenderType.solid();
            case CUTOUT_MIPPED -> RenderType.cutoutMipped();
            case CUTOUT -> RenderType.cutout();
            case TRANSLUCENT -> RenderType.translucent();
            default -> null;
        };
        if (type == null) return 0;
        // what the legacy code drew before this pass (the stencil mask of the portal) reaches the target first
        org.kylepitcock.legacyconnector.v1_7_10.client.RenderContext.flushPending();
        Matrix4f modelView = new Matrix4f(), projection = new Matrix4f();
        if (!org.kylepitcock.legacyconnector.v1_7_10.client.RenderContext.legacyViewMatrices(modelView, projection)) return 0;
        double x = Mth.lerp(partialTicks, camera.xOld, camera.getX());
        double y = Mth.lerp(partialTicks, camera.yOld, camera.getY());
        double z = Mth.lerp(partialTicks, camera.zOld, camera.getZ());
        drawing = true;
        try {
            mc.levelRenderer.renderSectionLayer(type, x, y, z, modelView, projection);
            return 1;
        } catch (RuntimeException e) {
            if (!failureLogged) {
                failureLogged = true;
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/SecondView").warn("A legacy second world view could not draw its terrain", e);
            }
            return 0;
        } finally {
            drawing = false;
        }
    }

    // ------------------------------------------------------------------ a whole second view: renderWorld

    /** Whether a whole second view is being drawn (the level renderer then keeps its own view area and visibility, and skips its own compile pass). */
    private static boolean wholeView;

    public static boolean drawingWholeView() {
        return wholeView;
    }

    /**
     * Draws the client level as seen from {@code camera} into {@code target}, as legacy {@code EntityRenderer.renderWorld} drew it into the
     * bound framebuffer (a camera monitor, a mirror, a portal texture). The view uses the game's field of view and render distance and the
     * sections the level renderer has compiled: those in the view's frustum within the render distance, nearest first. Nothing of the main
     * view changes: its camera, cull frustum, visible sections, translucency sort position, projection, fog and target are restored after,
     * the view area does not move and no section is marked dirty. Sections this view shows that were already dirty are rebuilt as the main
     * view rebuilds its own (1.12 updated the chunks of the view it drew), so a change only this view looks at shows up in it; the main
     * view's own compile pass is skipped for the frame. One call draws one frame; how often is the
     * caller's choice. Returns false when nothing was drawn (no level, another world, or already inside a second view).
     */
    public static boolean renderWorld(Entity camera, float partialTick, com.mojang.blaze3d.pipeline.RenderTarget target) {
        if (!RenderSystem.isOnRenderThread() || drawing || wholeView || camera == null || target == null) return false;
        Minecraft mc = Minecraft.getInstance();
        var lr = mc.levelRenderer;
        if (mc.level == null || lr == null || lr.viewArea == null || camera.level() != mc.level) return false;
        org.kylepitcock.legacyconnector.v1_7_10.client.RenderContext.flushPending();

        var view = new net.minecraft.client.Camera();
        view.setup(mc.level, camera, false, false, partialTick);
        double fov = mc.options.fov().get().intValue();
        float far = mc.options.getEffectiveRenderDistance() * 16.0F;
        Matrix4f projection = new Matrix4f().setPerspective((float) Math.toRadians(fov),
                (float) target.width / (float) Math.max(1, target.height), 0.05F, far * 4.0F);
        Matrix4f rotation = new Matrix4f().rotation(view.rotation().conjugate(new org.joml.Quaternionf()));
        var position = view.getPosition();

        // what the main view holds now
        var savedTarget = mc.getMainRenderTarget();
        var savedFrustum = lr.cullingFrustum;
        var savedSections = new java.util.ArrayList<>(lr.visibleSections);
        double tx = lr.xTransparentOld, ty = lr.yTransparentOld, tz = lr.zTransparentOld;
        Matrix4f savedProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var savedSorting = RenderSystem.getVertexSorting();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        float[] fogColor = RenderSystem.getShaderFogColor().clone();
        var fogShape = RenderSystem.getShaderFogShape();
        // renderLevel prepares the block entity and entity dispatchers with this view's camera; anything drawn before the next frame reads them
        var beDispatcher = mc.getBlockEntityRenderDispatcher();
        var entityDispatcher = mc.getEntityRenderDispatcher();
        var savedBeCamera = beDispatcher.camera;
        var savedEntityCamera = entityDispatcher.camera;
        var savedOrientation = entityDispatcher.cameraOrientation() == null ? null : new org.joml.Quaternionf(entityDispatcher.cameraOrientation());

        Runnable sodiumRestore = null;
        wholeView = true;
        try {
            mc.mainRenderTarget = target;
            target.bindWrite(true);
            RenderSystem.setProjectionMatrix(projection, com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
            lr.prepareCullFrustum(position, rotation, projection);
            visibleFrom(lr, lr.cullingFrustum, position, far);
            // Sodium draws from its own section lists, which the skipped setupRender would have built: build them for this camera
            sodiumRestore = org.kylepitcock.legacyconnector.compat.SodiumSecondView.begin(view, lr.cullingFrustum);
            // the main view's translucent sections keep their sort: the view seems to stand where they were sorted from
            lr.xTransparentOld = position.x;
            lr.yTransparentOld = position.y;
            lr.zTransparentOld = position.z;
            lr.renderLevel(fixedDelta(partialTick), false, view, mc.gameRenderer, mc.gameRenderer.lightTexture(), rotation, projection);
            return true;
        } catch (RuntimeException e) {
            if (!failureLogged) {
                failureLogged = true;
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/SecondView").warn("A legacy second world view could not be drawn", e);
            }
            return false;
        } finally {
            if (sodiumRestore != null) sodiumRestore.run();
            wholeView = false;
            mc.mainRenderTarget = savedTarget;
            lr.cullingFrustum = savedFrustum;
            lr.visibleSections.clear();
            lr.visibleSections.addAll(savedSections);
            lr.xTransparentOld = tx;
            lr.yTransparentOld = ty;
            lr.zTransparentOld = tz;
            RenderSystem.setProjectionMatrix(savedProjection, savedSorting);
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
            RenderSystem.setShaderFogColor(fogColor[0], fogColor[1], fogColor[2], fogColor[3]);
            RenderSystem.setShaderFogShape(fogShape);
            beDispatcher.camera = savedBeCamera;
            entityDispatcher.camera = savedEntityCamera;
            if (savedOrientation != null) entityDispatcher.overrideCameraOrientation(savedOrientation);
            target.bindWrite(true);
        }
    }

    /**
     * The sections in the frustum within {@code range} blocks of the position, nearest first, as the level's visible list: the compiled ones
     * with blocks or block entities. A dirty section among them (changed since it was compiled, e.g. a block placed where only this view looks)
     * is rebuilt the way the main view rebuilds its own (asynchronously; it keeps its old compiled state until the new one is uploaded), as
     * 1.12's renderWorld updated the chunks of the view it drew. Nothing is marked dirty here: the frame costs at most its own sections.
     */
    private static void visibleFrom(net.minecraft.client.renderer.LevelRenderer lr, net.minecraft.client.renderer.culling.Frustum frustum,
            net.minecraft.world.phys.Vec3 position, double range) {
        var out = new java.util.ArrayList<net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection>();
        var rebuild = new java.util.ArrayList<net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection>();
        var light = Minecraft.getInstance().level.getLightEngine();
        double max = (range + 16.0) * (range + 16.0);
        for (var section : lr.viewArea.sections) {
            if (section == null) continue;
            var o = section.getOrigin();
            double dx = o.getX() + 8 - position.x, dy = o.getY() + 8 - position.y, dz = o.getZ() + 8 - position.z;
            if (dx * dx + dy * dy + dz * dz > max) continue;
            if (!frustum.isVisible(section.getBoundingBox())) continue;
            if (section.isDirty() && light.lightOnInSection(net.minecraft.core.SectionPos.of(o))) rebuild.add(section);
            var compiled = section.getCompiled();
            if (compiled == net.minecraft.client.renderer.chunk.SectionRenderDispatcher.CompiledSection.UNCOMPILED) continue;
            if (compiled.hasNoRenderableLayers() && compiled.getRenderableBlockEntities().isEmpty()) continue;
            out.add(section);
        }
        if (!rebuild.isEmpty()) {
            var cache = new net.minecraft.client.renderer.chunk.RenderRegionCache();
            var dispatcher = lr.getSectionRenderDispatcher();
            for (var section : rebuild) {
                section.rebuildSectionAsync(dispatcher, cache);
                section.setNotDirty();
            }
        }
        out.sort(java.util.Comparator.comparingDouble(s -> s.getOrigin().distToCenterSqr(position)));
        lr.visibleSections.clear();
        lr.visibleSections.addAll(out);
    }

    /** A delta tracker at one partial tick (the frame of the caller). */
    private static net.minecraft.client.DeltaTracker fixedDelta(float partialTick) {
        return new net.minecraft.client.DeltaTracker() {
            @Override
            public float getGameTimeDeltaTicks() {
                return partialTick;
            }

            @Override
            public float getGameTimeDeltaPartialTick(boolean runsNormally) {
                return partialTick;
            }

            @Override
            public float getRealtimeDeltaTicks() {
                return partialTick;
            }
        };
    }
}
