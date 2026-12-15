package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MiscCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A tab-button sheet a 1.20.1 mod set through a static accessor of {@code TabButton.TEXTURE_LOCATION} (a Cumulus menu theme): 1.21.1 draws the tab from
 * the {@code widget/tab*} sprites, 1.20.1 nine-sliced the sheet (130x24 per state, borders 2/2/2/0, rows: selected, selected+hovered, plain, hovered). The
 * sheet is drawn that way; without one (vanilla's own art, {@link MiscCompat#setTabButtonTexture}) the sprite is drawn as before.
 */
@Mixin(TabButton.class)
public abstract class TabButtonLegacyTexture1201Mixin extends AbstractWidget {
    private TabButtonLegacyTexture1201Mixin(int x, int y, int w, int h, Component message) {
        super(x, y, w, h, message);
    }

    @Shadow
    public abstract boolean isSelected();

    @Redirect(method = "renderWidget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"), require = 0)
    private void legacyconnector$legacySheet(GuiGraphics g, ResourceLocation sprite, int x, int y, int w, int h) {
        ResourceLocation sheet = MiscCompat.tabButtonOverride();
        if (sheet == null) {
            g.blitSprite(sprite, x, y, w, h);
            return;
        }
        int row = isSelected() && isHoveredOrFocused() ? 1 : isSelected() ? 0 : isHoveredOrFocused() ? 3 : 2;
        nineSliced(g, sheet, x, y, w, h, row * 24);
    }

    /** 1.20.1's {@code blitNineSliced(sheet, x, y, w, h, 2, 2, 2, 0, 130, 24, 0, v)}: corners and borders as they are, edges and middle tiled. */
    private static void nineSliced(GuiGraphics g, ResourceLocation sheet, int x, int y, int w, int h, int v) {
        final int sw = 130, sh = 24, l = 2, t = 2, r = 2;
        int midW = Math.max(0, w - l - r);
        int midH = Math.max(0, h - t);
        g.blit(sheet, x, y, 0, v, l, t);
        g.blit(sheet, x + w - r, y, sw - r, v, r, t);
        tiled(g, sheet, x + l, y, midW, t, l, v, sw - l - r, t);
        tiled(g, sheet, x, y + t, l, midH, 0, v + t, l, sh - t);
        tiled(g, sheet, x + w - r, y + t, r, midH, sw - r, v + t, r, sh - t);
        tiled(g, sheet, x + l, y + t, midW, midH, l, v + t, sw - l - r, sh - t);
    }

    private static void tiled(GuiGraphics g, ResourceLocation sheet, int x, int y, int w, int h, int u, int v, int tileW, int tileH) {
        for (int dx = 0; dx < w; dx += tileW) {
            for (int dy = 0; dy < h; dy += tileH) {
                g.blit(sheet, x + dx, y + dy, u, v, Math.min(tileW, w - dx), Math.min(tileH, h - dy));
            }
        }
    }
}
