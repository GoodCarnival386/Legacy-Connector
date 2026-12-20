package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.util.Mth;

/**
 * Minecraft 1.18.2-1.19.2's {@code ToastComponent.ToastInstance}: one toast in one of the component's five slots, drawn by
 * {@link #render(int, int, PoseStack)} at its slot index. 1.19.3 replaced it with a package-private class of a toast's slot range, so mods that replace
 * the toast component (a toast-control mod, advancement plaques) and keep instances of their own lost their constructor and render. Forward stage C
 * renames the old class to this one ({@code forward/1.19.2/mc-classes.tsv}); the component's old {@code visible} array is {@link Toasts1192#visible}.
 * Fields and methods keep the old names, so a mod's subclass (its own animation, timing or layout) reads and overrides them as it did.
 */
public class ToastInstance1192<T extends Toast> {
    private static final long ANIMATION_TIME = 600L;

    /** The component that holds this instance (the old inner class's outer instance). */
    protected final ToastComponent component;
    public final T toast;
    public long animationTime = -1L;
    public long visibleTime = -1L;
    public Toast.Visibility visibility = Toast.Visibility.SHOW;

    public ToastInstance1192(ToastComponent component, T toast) {
        this.component = component;
        this.toast = toast;
    }

    public T getToast() {
        return toast;
    }

    protected float getVisibility(long time) {
        float f = Mth.clamp((float) (time - animationTime) / (float) ANIMATION_TIME, 0.0F, 1.0F);
        f *= f;
        return visibility == Toast.Visibility.HIDE ? 1.0F - f : f;
    }

    /**
     * Draws the toast in slot {@code index} at the right edge of a screen {@code width} wide; true once it has slid out (the component then frees the
     * slot). 1.19.2 moved the model-view matrix; the 1.21.1 toast draws through a {@code GuiGraphics}, so this moves its pose instead.
     */
    public boolean render(int width, int index, PoseStack poseStack) {
        long now = Util.getMillis();
        if (animationTime == -1L) {
            animationTime = now;
            visibility.playSound(component.getMinecraft().getSoundManager());
        }
        if (visibility == Toast.Visibility.SHOW && now - animationTime <= ANIMATION_TIME) visibleTime = now;
        GuiGraphics g = Gui1192.graphics(poseStack);
        g.pose().pushPose();
        g.pose().translate((float) width - (float) toast.width() * getVisibility(now), (float) (index * toast.height()), (float) (800 + index));
        Toast.Visibility next = toast.render(g, component, now - visibleTime);
        g.pose().popPose();
        if (next != visibility) {
            animationTime = now - (long) ((int) ((1.0F - getVisibility(now)) * ANIMATION_TIME));
            visibility = next;
            visibility.playSound(component.getMinecraft().getSoundManager());
        }
        return visibility == Toast.Visibility.HIDE && now - animationTime > ANIMATION_TIME;
    }
}
