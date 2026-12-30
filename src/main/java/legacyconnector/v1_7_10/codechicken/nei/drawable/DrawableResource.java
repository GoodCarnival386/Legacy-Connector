package legacyconnector.v1_7_10.codechicken.nei.drawable;

import legacyconnector.v1_7_10.codechicken.nei.Image;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** A part of a texture with empty space around it. Drawn larger, its borders ("slices") keep their size and the middle repeats. */
public class DrawableResource extends Image implements Drawable {
    private final ResourceLocation resourceLocation;
    private final int textureWidth, textureHeight;
    private final int paddingTop, paddingBottom, paddingLeft, paddingRight;
    private final int sliceLeft, sliceRight, sliceTop, sliceBottom;

    public DrawableResource(ResourceLocation texture, int u, int v, int width, int height, int paddingTop, int paddingBottom, int paddingLeft,
            int paddingRight, int textureWidth, int textureHeight) {
        this(texture, u, v, width, height, paddingTop, paddingBottom, paddingLeft, paddingRight, textureWidth, textureHeight, 0, 0, 0, 0);
    }

    public DrawableResource(ResourceLocation texture, int u, int v, int width, int height, int paddingTop, int paddingBottom, int paddingLeft,
            int paddingRight, int textureWidth, int textureHeight, int sliceLeft, int sliceRight, int sliceTop, int sliceBottom) {
        super(u, v, width, height);
        this.resourceLocation = texture;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.paddingTop = paddingTop;
        this.paddingBottom = paddingBottom;
        this.paddingLeft = paddingLeft;
        this.paddingRight = paddingRight;
        this.sliceLeft = sliceLeft;
        this.sliceRight = sliceRight;
        this.sliceTop = sliceTop;
        this.sliceBottom = sliceBottom;
    }

    @Override
    public int getWidth() {
        return width + paddingLeft + paddingRight;
    }

    @Override
    public int getHeight() {
        return height + paddingTop + paddingBottom;
    }

    public int getTextureWidth() {
        return textureWidth;
    }

    public int getTextureHeight() {
        return textureHeight;
    }

    public void bindTexture() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(resourceLocation);
    }

    @Override
    public void draw(int x, int y) {
        draw(x, y, 0, 0, 0, 0);
    }

    /** Without so many pixels of each side. */
    public void draw(int x, int y, int maskTop, int maskBottom, int maskLeft, int maskRight) {
        drawing(tess -> addQuad(tess, x + maskLeft, y + maskTop, maskLeft, maskTop, width - maskRight - maskLeft, height - maskBottom - maskTop));
    }

    @Override
    public void draw(int x, int y, int w, int h) {
        if (w == getWidth() && h == getHeight()) {
            draw(x, y);
            return;
        }
        int middleW = width - sliceLeft - sliceRight, middleH = height - sliceTop - sliceBottom;
        int fillW = w - paddingLeft - paddingRight - sliceLeft - sliceRight, fillH = h - paddingTop - paddingBottom - sliceTop - sliceBottom;
        if (middleW <= 0 || middleH <= 0 || fillW <= 0 || fillH <= 0) return;
        int right = x + sliceLeft + fillW, bottom = y + sliceTop + fillH, u2 = sliceLeft + middleW, v2 = sliceTop + middleH;
        drawing(tess -> {
            for (int dx = 0; dx < fillW; dx += middleW) {
                int tileW = Math.min(middleW, fillW - dx), tileX = x + sliceLeft + dx;
                addQuad(tess, tileX, y, sliceLeft, 0, tileW, sliceTop);
                addQuad(tess, tileX, bottom, sliceLeft, v2, tileW, sliceBottom);
                for (int dy = 0; dy < fillH; dy += middleH) addQuad(tess, tileX, y + sliceTop + dy, sliceLeft, sliceTop, tileW, Math.min(middleH, fillH - dy));
            }
            for (int dy = 0; dy < fillH; dy += middleH) {
                int tileH = Math.min(middleH, fillH - dy), tileY = y + sliceTop + dy;
                addQuad(tess, x, tileY, 0, sliceTop, sliceLeft, tileH);
                addQuad(tess, right, tileY, u2, sliceTop, sliceRight, tileH);
            }
            addQuad(tess, x, y, 0, 0, sliceLeft, sliceTop);
            addQuad(tess, right, y, u2, 0, sliceRight, sliceTop);
            addQuad(tess, x, bottom, 0, v2, sliceLeft, sliceBottom);
            addQuad(tess, right, bottom, u2, v2, sliceRight, sliceBottom);
        });
    }

    private void drawing(java.util.function.Consumer<Tessellator> quads) {
        boolean textured = GL11.glGetBoolean(3553);
        GL11.glEnable(3553);
        bindTexture();
        Tessellator tess = Tessellator.mcc$get$instance();
        tess.startDrawingQuads();
        quads.accept(tess);
        tess.draw();
        if (!textured) GL11.glDisable(3553);
    }

    /** A piece of the part; the tiny shift keeps the edge pixels off the neighbours of the part in the texture. */
    private void addQuad(Tessellator tess, int x, int y, int u, int v, int w, int h) {
        if (w <= 0 || h <= 0) return;
        double left = x + paddingLeft + 0.015625, top = y + paddingTop + 0.015625;
        float scaleU = 1F / textureWidth, scaleV = 1F / textureHeight;
        float u1 = (this.x + u) * scaleU, u2 = (this.x + u + w) * scaleU, v1 = (this.y + v) * scaleV, v2 = (this.y + v + h) * scaleV;
        tess.addVertexWithUV(left, top + h, 0, u1, v2);
        tess.addVertexWithUV(left + w, top + h, 0, u2, v2);
        tess.addVertexWithUV(left + w, top, 0, u2, v1);
        tess.addVertexWithUV(left, top, 0, u1, v1);
    }
}
