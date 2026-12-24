package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyListBackground1192;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyListLook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Up to 1.20.4 a list's render (read in 1.16.5, 1.18.2, 1.19.2 and 1.20.1) called the empty hook {@code renderBackground}, then drew the dirt unless
 * {@code setRenderBackground(false)}, the bars and shades above and below unless {@code setRenderTopAndBottom(false)}, and the box around the chosen row
 * unless {@code setRenderSelection(false)}. 1.21.1 has its own texture, lines and box in their place: they are left out for the same lists. All three
 * start as true, so a list no old mod touched is drawn as before.
 */
@Mixin(AbstractSelectionList.class)
public abstract class AbstractSelectionListLookLegacy1201Mixin implements LegacyListLook {
    @Unique
    private boolean legacyconnector$noBackground, legacyconnector$noTopAndBottom, legacyconnector$noSelection;

    @Override
    public void legacyconnector$renderBackground(boolean render) {
        legacyconnector$noBackground = !render;
    }

    @Override
    public void legacyconnector$renderTopAndBottom(boolean render) {
        legacyconnector$noTopAndBottom = !render;
    }

    @Override
    public void legacyconnector$renderSelection(boolean render) {
        legacyconnector$noSelection = !render;
    }

    @Inject(method = "renderListBackground", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$background(GuiGraphics graphics, CallbackInfo ci) {
        if (this instanceof LegacyListBackground1192 own) own.renderBackground(graphics.pose());
        if (legacyconnector$noBackground) ci.cancel();
    }

    @Inject(method = "renderListSeparators", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$topAndBottom(GuiGraphics graphics, CallbackInfo ci) {
        if (legacyconnector$noTopAndBottom) ci.cancel();
    }

    @Inject(method = "renderSelection", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$selection(GuiGraphics graphics, int top, int width, int height, int outer, int inner, CallbackInfo ci) {
        if (legacyconnector$noSelection) ci.cancel();
    }
}
