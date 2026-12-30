package legacyconnector.v1_7_10.codechicken.nei.drawable;

import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** A part of a texture as an icon; the texture is 256 x 256 when nothing else is said. */
public class DrawableBuilder {
    private final ResourceLocation resourceLocation;
    private int u, v, width, height;
    private int textureWidth = 256, textureHeight = 256;
    private int paddingTop, paddingBottom, paddingLeft, paddingRight;
    private int sliceLeft, sliceRight, sliceTop, sliceBottom;

    public DrawableBuilder(String texture, int u, int v, int width, int height) {
        this(new ResourceLocation(texture), u, v, width, height);
    }

    public DrawableBuilder(ResourceLocation texture, int u, int v, int width, int height) {
        this.resourceLocation = texture;
        this.u = u;
        this.v = v;
        this.width = width;
        this.height = height;
    }

    public DrawableBuilder setTextureSize(int width, int height) {
        textureWidth = width;
        textureHeight = height;
        return this;
    }

    public DrawableBuilder addPadding(int top, int bottom, int left, int right) {
        paddingTop = top;
        paddingBottom = bottom;
        paddingLeft = left;
        paddingRight = right;
        return this;
    }

    /** The borders that keep their size when the icon is stretched. */
    public DrawableBuilder setSlices(int left, int right, int top, int bottom) {
        sliceLeft = left;
        sliceRight = right;
        sliceTop = top;
        sliceBottom = bottom;
        return this;
    }

    public DrawableBuilder trim(int top, int bottom, int left, int right) {
        u += left;
        v += top;
        width -= left + right;
        height -= top + bottom;
        return this;
    }

    public DrawableResource build() {
        return new DrawableResource(resourceLocation, u, v, width, height, paddingTop, paddingBottom, paddingLeft, paddingRight,
                textureWidth, textureHeight, sliceLeft, sliceRight, sliceTop, sliceBottom);
    }
}
