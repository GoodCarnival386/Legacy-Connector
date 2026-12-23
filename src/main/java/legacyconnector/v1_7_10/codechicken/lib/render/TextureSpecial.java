package legacyconnector.v1_7_10.codechicken.lib.render;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_7_10.net.minecraft.client.resources.IResourceManager;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** A sprite whose pixels the mod hands over instead of naming a texture file. */
public class TextureSpecial extends TextureAtlasSprite implements TextureUtils.IIconSelfRegister {
    private final List<TextureDataHolder> frames = new ArrayList<>();
    private boolean selfRegister;
    public int atlasIndex;

    protected TextureSpecial(String name) {
        super(name);
    }

    public TextureSpecial addTexture(TextureDataHolder t) {
        frames.add(t);
        return this;
    }

    /** An empty (transparent) square. */
    public TextureSpecial blank(int size) {
        return addTexture(new TextureDataHolder(size, size));
    }

    /** Registers itself each time its atlas is made. */
    public TextureSpecial selfRegister() {
        selfRegister = true;
        TextureUtils.addIconRegistrar(this);
        return this;
    }

    @Override
    public void registerIcons(IIconRegister register) {
        if (selfRegister) ((TextureMap) register).setTextureEntry(getIconName(), this);
    }

    @Override
    public int atlasIndex() {
        return atlasIndex;
    }

    @Override
    public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
        return true;
    }

    @Override
    public boolean load(IResourceManager manager, ResourceLocation location) {
        if (frames.isEmpty()) throw new RuntimeException("No base frame for texture: " + getIconName());
        for (TextureDataHolder t : frames) addFrame(t.data, t.width, t.height);
        return false; // loaded: stitch it
    }

    public void addFrame(int[] data, int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, width, height, data, 0, width);
        loadSprite(new BufferedImage[] {img}, null, false);
    }
}
