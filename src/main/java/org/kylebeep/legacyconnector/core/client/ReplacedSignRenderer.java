package org.kylebeep.legacyconnector.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The game's signs drawn by a renderer a legacy mod bound to {@code TileEntitySign}, as {@code bindTileEntitySpecialRenderer} replaced the game's own one
 * (a sign that shows a picture). Each legacy version adds a lane with its renderer registry; asked when a sign is drawn, so it does not matter when the mod
 * binds. The mod's {@code super} call draws the modern sign ({@link #drawModern}). Hanging signs stay the game's: the old versions had none.
 */
public abstract class ReplacedSignRenderer implements BlockEntityRenderer<SignBlockEntity> {
    private static final List<ReplacedSignRenderer> LANES = new CopyOnWriteArrayList<>();
    /** Above 0 while a mod's renderer draws a sign (render thread only): the renderer asked for then is the game's. */
    private static int drawing;

    private volatile BlockEntityRenderer<SignBlockEntity> modern;

    public static void add(ReplacedSignRenderer lane) {
        LANES.add(lane);
    }

    /** The renderer for a block entity whose own one is {@code modern}. */
    @SuppressWarnings("unchecked")
    public static <E extends BlockEntity> BlockEntityRenderer<E> of(E be, BlockEntityRenderer<E> modern) {
        if (LANES.isEmpty() || modern == null || !(be instanceof SignBlockEntity) || be.getType() != BlockEntityType.SIGN || be.getLevel() == null) return modern;
        if (RenderSystem.isOnRenderThread() && drawing > 0) return modern;
        for (ReplacedSignRenderer lane : LANES) {
            if (!lane.bound()) continue;
            lane.modern = (BlockEntityRenderer<SignBlockEntity>) modern;
            return (BlockEntityRenderer<E>) lane;
        }
        return modern;
    }

    /** Draws a sign with the game's renderer, the pose at its block. */
    public static void drawModern(SignBlockEntity sign, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        drawing++;
        try {
            BlockEntityRenderer<SignBlockEntity> renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(sign);
            if (renderer != null) renderer.render(sign, partialTick, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        } finally {
            drawing--;
        }
    }

    /**
     * Whether a renderer class can stand for the game's: a mod's class whose nearest layer class is one of {@code drawing}, those that draw the sign themselves
     * when the mod calls {@code super}. With any other base the sign would vanish where the mod leaves it to the game.
     */
    public static boolean replaces(Class<?> renderer, Set<Class<?>> drawing) {
        if (renderer == null || ofLayer(renderer)) return false;
        Class<?> base = renderer;
        while (base != null && !ofLayer(base)) base = base.getSuperclass();
        return base != null && drawing.contains(base);
    }

    private static boolean ofLayer(Class<?> type) {
        return type.getName().startsWith("legacyconnector.");
    }

    /** Whether a mod of this version bound a renderer to the sign. */
    protected abstract boolean bound();

    /** Draws the sign's legacy tile entity with that renderer. */
    protected abstract void draw(SignBlockEntity sign, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay);

    @Override
    public void render(SignBlockEntity sign, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        drawing++;
        try {
            draw(sign, partialTick, pose, buffers, light, overlay);
        } finally {
            drawing--;
        }
    }

    @Override
    public boolean shouldRenderOffScreen(SignBlockEntity sign) {
        var game = modern;
        return game != null && game.shouldRenderOffScreen(sign);
    }

    @Override
    public int getViewDistance() {
        var game = modern;
        return game == null ? 64 : game.getViewDistance();
    }

    @Override
    public boolean shouldRender(SignBlockEntity sign, Vec3 camera) {
        var game = modern;
        return game == null ? BlockEntityRenderer.super.shouldRender(sign, camera) : game.shouldRender(sign, camera);
    }

    /** No limit: what a mod draws in a sign's place is mostly larger than the block, and it widened the box in the game's class, which has no place here. */
    @Override
    public AABB getRenderBoundingBox(SignBlockEntity sign) {
        return AABB.INFINITE;
    }
}
