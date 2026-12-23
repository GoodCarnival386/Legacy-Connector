package org.kylepitcock.legacyconnector.v1_8_9.bridge;

import com.mojang.authlib.GameProfile;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped;
import legacyconnector.v1_12_2.net.minecraft.client.multiplayer.PlayerControllerMP;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderGlobal;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntitySkullRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;

/** The client half of {@link Redirects189}: 1.8.9 client members whose 1.12.2 form has another shape (rows of {@code forward/1.8.9}). */
public final class Client189 {
    private Client189() {}

    /** {@code RenderManager.doRenderEntity}: true when a renderer drew the entity. */
    public static boolean doRenderEntity(Object manager, Entity entity, double x, double y, double z, float yaw, float partialTicks, boolean hideDebugBox) {
        RenderManager m = (RenderManager) manager;
        if (entity == null || m.getEntityRenderObject(entity) == null) return false;
        m.renderEntity(entity, x, y, z, yaw, partialTicks, hideDebugBox);
        return true;
    }

    /** {@code PlayerControllerMP.windowClick} with the click mode as a number; the cursor's stack is null when empty (the mod's convention, applied by the caller's bytecode). */
    public static ItemStack windowClick(Object controller, int windowId, int slot, int button, int mode, EntityPlayer player) {
        return ((PlayerControllerMP) controller).windowClick(windowId, slot, button, (ClickType) Redirects189.clickType(mode), player);
    }

    /** {@code TileEntitySkullRenderer.renderSkull} before 1.9 gave the dragon's jaw a time. */
    public static void renderSkull(Object renderer, float x, float y, float z, EnumFacing facing, float rotation, int type, GameProfile profile, int destroyStage) {
        ((TileEntitySkullRenderer) renderer).renderSkull(x, y, z, facing, rotation, type, profile, destroyStage, 0.0F);
    }

    /** {@code RenderGlobal.drawSelectionBoundingBox(box)}: the twelve edges in the current colour (1.9 made the colour an argument). */
    public static void drawSelectionBoundingBox(AxisAlignedBB box) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(1, DefaultVertexFormats.POSITION);
        for (double[] p : edges(box)) buffer.pos(p[0], p[1], p[2]).endVertex();
        tessellator.draw();
    }

    /** {@code RenderGlobal.drawOutlinedBoundingBox(box, red, green, blue, alpha)}: the same edges in a colour of 0 to 255 per part. */
    public static void drawOutlinedBoundingBox(AxisAlignedBB box, int red, int green, int blue, int alpha) {
        RenderGlobal.drawSelectionBoundingBox(box, red / 255.0F, green / 255.0F, blue / 255.0F, alpha / 255.0F);
    }

    /** The ends of a box's twelve edges, two points each. */
    static double[][] edges(AxisAlignedBB b) {
        double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
        double[][] out = new double[24][];
        int n = 0;
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                for (int end = 0; end < 2; end++) out[n++] = new double[] {xs[end], ys[i], zs[j]};
                for (int end = 0; end < 2; end++) out[n++] = new double[] {xs[i], ys[end], zs[j]};
                for (int end = 0; end < 2; end++) out[n++] = new double[] {xs[i], ys[j], zs[end]};
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ the biped model's arms: 1.8 had a flag for the bow and a number per hand, 1.9 one pose per arm

    /** {@code ModelBiped.aimedBow}. */
    public static boolean aimedBow(ModelBiped model) {
        return model.rightArmPose == ModelBiped.ArmPose.BOW_AND_ARROW;
    }

    public static void setAimedBow(ModelBiped model, boolean aimed) {
        if (aimed) model.rightArmPose = ModelBiped.ArmPose.BOW_AND_ARROW;
        else if (aimedBow(model)) model.rightArmPose = ModelBiped.ArmPose.EMPTY;
    }

    /** {@code ModelBiped.heldItemRight}: 0 nothing, 1 an item, 3 blocking with it. */
    public static int heldItemRight(ModelBiped model) {
        return held(model.rightArmPose);
    }

    /** Vanilla set the held item first and the bow flag after it, for every entity it drew. */
    public static void setHeldItemRight(ModelBiped model, int held) {
        model.rightArmPose = pose(model.rightArmPose, held);
    }

    public static int heldItemLeft(ModelBiped model) {
        return held(model.leftArmPose);
    }

    public static void setHeldItemLeft(ModelBiped model, int held) {
        model.leftArmPose = pose(model.leftArmPose, held);
    }

    static int held(ModelBiped.ArmPose pose) {
        return pose == null || pose == ModelBiped.ArmPose.EMPTY ? 0 : pose == ModelBiped.ArmPose.BLOCK ? 3 : 1;
    }

    /** An aimed bow is a held item too: the number alone does not lower it. */
    static ModelBiped.ArmPose pose(ModelBiped.ArmPose now, int held) {
        if (held == 0) return ModelBiped.ArmPose.EMPTY;
        if (held == 3) return ModelBiped.ArmPose.BLOCK;
        return now == ModelBiped.ArmPose.BOW_AND_ARROW ? now : ModelBiped.ArmPose.ITEM;
    }

    // ------------------------------------------------------------------ members 1.9 gave a hand or took a result from

    /** {@code RenderManager.renderEntityStatic}: true when a renderer drew the entity. */
    public static boolean renderEntityStatic(Object manager, Entity entity, float partialTicks, boolean hideDebugBox) {
        RenderManager m = (RenderManager) manager;
        if (entity == null || m.getEntityRenderObject(entity) == null) return false;
        m.renderEntityStatic(entity, partialTicks, hideDebugBox);
        return true;
    }

    /** {@code ItemRenderer.resetEquippedProgress()}: the held item comes up again. */
    public static void resetEquippedProgress(Object renderer) {
        ((legacyconnector.v1_12_2.net.minecraft.client.renderer.ItemRenderer) renderer).resetEquippedProgress(legacyconnector.v1_12_2.net.minecraft.util.EnumHand.MAIN_HAND);
    }

    /** {@code PlayerControllerMP.onPlayerRightClick}: a click on a block with the held item; true when it did something. */
    public static boolean onPlayerRightClick(Object controller, legacyconnector.v1_12_2.net.minecraft.client.entity.EntityPlayerSP player, legacyconnector.v1_12_2.net.minecraft.client.multiplayer.WorldClient world,
            ItemStack held, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, EnumFacing side, legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d point) {
        return ((PlayerControllerMP) controller).processRightClickBlock(player, world, pos, side, point, legacyconnector.v1_12_2.net.minecraft.util.EnumHand.MAIN_HAND)
                == legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS;
    }
}
