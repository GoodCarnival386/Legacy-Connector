package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.UseAnim;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 1.7.10's first-person item matrix, for {@code IItemRenderer}s drawing {@code EQUIPPED_FIRST_PERSON}: they are tuned to it
 * (Thaumcraft's Thaumometer undoes it to hold the device in front of the camera) and land off screen from the modern item
 * display transform. The main hand's pose is captured where NeoForge posts {@link RenderHandEvent} (camera bob and arm sway
 * applied, as in 1.7.10 before {@code renderItemInFirstPerson} placed the item), and the item is placed from it the 1.7.10 way.
 */
public final class FirstPersonPose {
    private static final Matrix4f POSE = new Matrix4f();
    private static final Matrix3f NORMAL = new Matrix3f();
    private static float equipProgress = 1.0F;
    private static float swing;
    private static long frame = -1;
    /** Whether vanilla places this frame's main-hand item itself (no mod cancelled the hand to draw it in its own place). */
    private static boolean vanillaHand;

    private FirstPersonPose() {}

    private record Kept(Matrix4f pose, Matrix3f normal, float raised, float swing, long frame, boolean vanillaHand) {}

    /**
     * The hand is drawn from {@code callers} now, by a mod that calls {@code renderItemInFirstPerson} itself (mostly in place of the game's): 1.7.10 went on
     * from the matrix it was called with. {@code raised}: 1 = fully up. To be ended with {@link #end}.
     */
    public static Object begin(PoseStack callers, float swung, float raised) {
        Kept kept = new Kept(new Matrix4f(POSE), new Matrix3f(NORMAL), equipProgress, swing, frame, vanillaHand);
        POSE.set(callers.last().pose());
        NORMAL.set(callers.last().normal());
        swing = swung;
        equipProgress = raised;
        vanillaHand = true;
        frame = now();
        return kept;
    }

    public static void end(Object before) {
        Kept kept = (Kept) before;
        POSE.set(kept.pose);
        NORMAL.set(kept.normal);
        equipProgress = kept.raised;
        swing = kept.swing;
        frame = kept.frame;
        vanillaHand = kept.vanillaHand;
    }

    private static long now() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return mc == null ? 0 : mc.getFrameTimeNs(); // null: a test
    }

    private static boolean registered;

    /** The stack the first person shows for the main hand's: the one a mod put into {@code ItemRenderer.itemToRender}. */
    public static net.minecraft.world.item.ItemStack shown(net.minecraft.world.item.ItemStack held) {
        if (!registered) return held;
        var renderer = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft().entityRenderer;
        return renderer == null || renderer.itemRenderer == null ? held : renderer.itemRenderer.mcc$shown(held);
    }

    public static void register() {
        registered = true;
        // last, cancelled events too: a mod that draws the hand itself (Create's Extendo Grip holds the item at the grip's tip) cancels it
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true, RenderHandEvent.class, e -> {
            if (e.getHand() != InteractionHand.MAIN_HAND) return;
            vanillaHand = !e.isCanceled();
            POSE.set(e.getPoseStack().last().pose());
            NORMAL.set(e.getPoseStack().last().normal());
            equipProgress = 1.0F - e.getEquipProgress(); // modern 0 = raised, 1.7.10 1 = raised
            swing = e.getSwingProgress();
            frame = now();
        });
    }

    /** How far the held item is raised, 1.7.10's {@code equippedProgress}. */
    public static float equipProgress() {
        return equipProgress;
    }

    /**
     * Replaces the pose with 1.7.10's first-person item matrix, up to Forge's {@code renderEquippedItem}. False when this
     * frame's hand pose is unknown or a mod draws the hand in its own place (the caller keeps its pose and the modern transform: the matrix
     * starts from the hand's pose and would pull the item back to where the bare hand holds it).
     */
    public static boolean apply(PoseStack pose, boolean turned) {
        if (frame != now() || !vanillaHand) return false;
        pose.last().pose().set(POSE);
        pose.last().normal().set(NORMAL);
        // ItemRenderer.renderItemInFirstPerson: an item in use (eaten, drunk, blocking, drawn) does not sway with the swing
        var player = net.minecraft.client.Minecraft.getInstance() == null ? null : net.minecraft.client.Minecraft.getInstance().player;
        var use = player != null && player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND ? player.getUseItem() : null;
        UseAnim anim = use == null || use.isEmpty() ? null : use.getUseAnimation();
        float left = 0.0F;
        int duration = 1;
        if (anim != null) {
            float partial = net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
            left = player.getUseItemRemainingTicks() - partial + 1.0F;
            duration = Math.max(1, use.getUseDuration(player));
        }
        place(pose, swing, equipProgress, anim, left, duration, turned);
        return true;
    }

    /**
     * The steps of {@code renderItemInFirstPerson} from the hand's pose to Forge's {@code renderEquippedItem}. {@code anim} is null when nothing is in use;
     * {@code left} is the use count left (partial ticks included); {@code turned} is the item's {@code shouldRotateAroundWhenRendering}.
     */
    static void place(PoseStack pose, float swing, float equipProgress, UseAnim anim, float left, int duration, boolean turned) {
        float f6 = Mth.sin(swing * Mth.PI);
        float f7 = Mth.sin(Mth.sqrt(swing) * Mth.PI);
        // eating and drinking raise the item to the mouth and shake it
        if (anim == UseAnim.EAT || anim == UseAnim.DRINK) {
            float done = 1.0F - left / duration;
            float rest = 1.0F - done;
            rest = rest * rest * rest;
            rest = rest * rest * rest;
            rest = rest * rest * rest;
            float raise = 1.0F - rest;
            pose.translate(0.0F, Mth.abs(Mth.cos(left / 4.0F * Mth.PI) * 0.1F) * (done > 0.2F ? 1 : 0), 0.0F);
            pose.translate(raise * 0.6F, -raise * 0.5F, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(raise * 90.0F));
            pose.mulPose(Axis.XP.rotationDegrees(raise * 10.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(raise * 30.0F));
        } else if (anim == null) {
            pose.translate(-f7 * 0.4F, Mth.sin(Mth.sqrt(swing) * Mth.PI * 2.0F) * 0.2F, -f6 * 0.2F);
        }
        pose.translate(0.7F * 0.8F, -0.65F * 0.8F - (1.0F - equipProgress) * 0.6F, -0.9F * 0.8F);
        pose.mulPose(Axis.YP.rotationDegrees(45.0F));
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.sin(swing * swing * Mth.PI) * 20.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(-f7 * 20.0F));
        pose.mulPose(Axis.XP.rotationDegrees(-f7 * 80.0F));
        pose.scale(0.4F, 0.4F, 0.4F);
        if (anim == UseAnim.BLOCK) {
            // a sword held up to block
            pose.translate(-0.5F, 0.2F, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(30.0F));
            pose.mulPose(Axis.XP.rotationDegrees(-80.0F));
            pose.mulPose(Axis.YP.rotationDegrees(60.0F));
        } else if (anim == UseAnim.BOW) {
            // a bow raised to the middle of the view, trembling and stretched as it is drawn
            pose.mulPose(Axis.ZP.rotationDegrees(-18.0F));
            pose.mulPose(Axis.YP.rotationDegrees(-12.0F));
            pose.mulPose(Axis.XP.rotationDegrees(-8.0F));
            pose.translate(-0.9F, 0.2F, 0.0F);
            float drawn = duration - left;
            float pull = drawn / 20.0F;
            pull = Math.min(1.0F, (pull * pull + pull * 2.0F) / 3.0F);
            if (pull > 0.1F) pose.translate(0.0F, Mth.sin((drawn - 0.1F) * 1.3F) * 0.01F * (pull - 0.1F), 0.0F);
            pose.translate(0.0F, 0.0F, pull * 0.1F);
            pose.mulPose(Axis.ZP.rotationDegrees(-335.0F));
            pose.mulPose(Axis.YP.rotationDegrees(-50.0F));
            pose.translate(0.0F, 0.5F, 0.0F);
            pose.scale(1.0F, 1.0F, 1.0F + pull * 0.2F);
            pose.translate(0.0F, -0.5F, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(50.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(335.0F));
        }
        // fishing rods and the like are turned to face the other way
        if (turned) pose.mulPose(Axis.YP.rotationDegrees(180.0F));
    }
}
