package org.kylepitcock.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Render1165;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.14's block entity renderer drew in the GL model-view space of the camera: {@code render(te, x, y, z, partialTicks, destroyStage)} with {@code x, y, z} the
 * block's position relative to the camera, and the mod's own {@code pushMatrix(); translated(x + .5, ...)}. 1.15 hands the renderer a {@code PoseStack}
 * already at the block. A 1.14.4 class that overrides the old method gets the 1.15 one (a {@code self:} row of forward/1.14.4/mc-bridges.tsv), which runs
 * the old method with the pose multiplied onto the model-view matrix of the fixed-function emulation of the 1.16.5 lane and the position (0, 0, 0), so
 * the mod's translation lands at the block. The destroy stage is -1 (1.15 draws the breaking overlay itself).
 */
public final class Render1144 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.14.4");
    private static final java.util.Set<String> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private Render1144() {}

    /** A 1.14.4 block entity renderer class (its {@code render(te, x, y, z, partialTicks, destroyStage)} override). */
    public interface OldBlockEntityRenderer {
        void render(BlockEntity blockEntity, double x, double y, double z, float partialTicks, int destroyStage);
    }

    /** The 1.15 {@code render(te, partialTicks, pose, buffers, light, overlay)} of a 1.14.4 renderer. */
    public static void blockEntityRender(Object renderer, BlockEntity blockEntity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(renderer instanceof OldBlockEntityRenderer old)) return;
        Render1165.pushMatrix();
        try {
            Render1165.multMatrix(pose.last().pose());
            old.render(blockEntity, 0.0, 0.0, 0.0, partialTicks, -1);
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(renderer.getClass().getName())) LOG.error("1.14.4 block entity renderer {} failed (logged once)", renderer.getClass().getName(), e);
        } finally {
            Render1165.popMatrix();
        }
    }

    // ------------------------------------------------------------------ entity renderers

    /** A 1.14.4 entity renderer class (its {@code render(entity, x, y, z, yaw, partialTicks)} override). */
    public interface OldEntityRenderer {
        void render(net.minecraft.world.entity.Entity entity, double x, double y, double z, float yaw, float partialTicks);
    }

    /** The same for a {@code LivingEntityRenderer} subclass (javac's bridge has the erasure {@code LivingEntity}). */
    public interface OldLivingRenderer {
        void render(net.minecraft.world.entity.LivingEntity entity, double x, double y, double z, float yaw, float partialTicks);
    }

    /** The same for a {@code MobRenderer} subclass (erasure {@code Mob}). */
    public interface OldMobRenderer {
        void render(net.minecraft.world.entity.Mob entity, double x, double y, double z, float yaw, float partialTicks);
    }

    /** The 1.15 arguments of the entity render running now on this thread, for the old method's super call ({@link #superEntityRender}). */
    private record EntityPass(PoseStack pose, MultiBufferSource buffers, int light) {}

    private static final ThreadLocal<EntityPass> ENTITY_PASS = new ThreadLocal<>();

    /** The 1.15 {@code render(entity, yaw, partialTicks, pose, buffers, light)} of a 1.14.4 renderer: the old method at (0, 0, 0) with the pose on the model-view. */
    public static void entityRender(Object renderer, net.minecraft.world.entity.Entity entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        if (renderer instanceof OldEntityRenderer old) entityPass(renderer, pose, buffers, light, () -> old.render(entity, 0.0, 0.0, 0.0, yaw, partialTicks));
    }

    /** {@link #entityRender} for a 1.14.4 {@code LivingEntityRenderer} subclass (the new method is the {@code Entity} one all renderers are called through). */
    public static void livingRender(Object renderer, net.minecraft.world.entity.Entity entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        if (renderer instanceof OldLivingRenderer old && entity instanceof net.minecraft.world.entity.LivingEntity living)
            entityPass(renderer, pose, buffers, light, () -> old.render(living, 0.0, 0.0, 0.0, yaw, partialTicks));
    }

    /** {@link #entityRender} for a 1.14.4 {@code MobRenderer} subclass. */
    public static void mobRender(Object renderer, net.minecraft.world.entity.Entity entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        if (renderer instanceof OldMobRenderer old && entity instanceof net.minecraft.world.entity.Mob mob)
            entityPass(renderer, pose, buffers, light, () -> old.render(mob, 0.0, 0.0, 0.0, yaw, partialTicks));
    }

    private static void entityPass(Object renderer, PoseStack pose, MultiBufferSource buffers, int light, Runnable old) {
        EntityPass outer = ENTITY_PASS.get();
        ENTITY_PASS.set(new EntityPass(pose, buffers, light));
        Render1165.pushMatrix();
        try {
            Render1165.multMatrix(pose.last().pose());
            old.run();
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(renderer.getClass().getName())) LOG.error("1.14.4 entity renderer {} failed (logged once)", renderer.getClass().getName(), e);
        } finally {
            Render1165.popMatrix();
            ENTITY_PASS.set(outer);
        }
    }

    /**
     * {@code super.render(entity, x, y, z, yaw, partialTicks)} in a 1.14.4 renderer whose parent is Minecraft's: the parent's 1.21.1 {@code render} (which draws
     * the model, its layers, the name) with the arguments the 1.15 call brought, called as a super call of the mod's class that extends Minecraft's renderer.
     * Outside such a call (no pass on this thread) it does nothing.
     */
    public static void superEntityRender(Object renderer, net.minecraft.world.entity.Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityPass pass = ENTITY_PASS.get();
        if (pass == null) return;
        Class<?> caller = renderer.getClass();
        while (caller.getSuperclass() != null && !caller.getSuperclass().getName().startsWith("net.minecraft.")) caller = caller.getSuperclass();
        try {
            java.lang.invoke.MethodHandle h = org.kylepitcock.legacyconnector.v1_20_1.migrate.SuperCalls.superMethod(renderer, caller.getName().replace('.', '/'), "render",
                    java.lang.invoke.MethodType.methodType(void.class, net.minecraft.world.entity.Entity.class, float.class, float.class, PoseStack.class,
                            MultiBufferSource.class, int.class));
            if (h != null) h.invoke(entity, yaw, partialTicks, pass.pose(), pass.buffers(), pass.light());
        } catch (Throwable t) {
            if (FAILED.add(caller.getName() + ".super")) LOG.error("1.14.4 entity renderer {}: super.render failed (logged once)", caller.getName(), t);
        }
    }

    // ------------------------------------------------------------------ EntityRenderDispatcher.playerRotY / playerRotX (1.15: the camera's orientation)

    public static float playerRotY(Object dispatcher) {
        return net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getYRot();
    }

    public static float playerRotX(Object dispatcher) {
        return net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getXRot();
    }

    /** 1.14 renderers set the angles before drawing a name or an item; the camera owns them now. */
    public static void setPlayerRot(Object dispatcher, float value) {}
}
