package org.kylebeep.legacyconnector.core.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

/**
 * An old GUI sheet put together from today's sprites. Its places are those of the game's own size; with a resource pack of a higher resolution the
 * whole sheet grows by that factor, as such a pack's own sheet did, and sprites the pack leaves alone are scaled up with it.
 */
public final class SheetArt {
    private static final int LARGEST = 4096;

    /** A sprite, its place, the size the game itself gives it and how much of that is copied. */
    private record Part(NativeImage image, int x, int y, int width, int height, int copyWidth, int copyHeight) {}

    /** Work on the finished sheet, all lengths times {@code scale}. */
    public interface Finish {
        void apply(NativeImage sheet, int scale);
    }

    private final List<Part> parts = new ArrayList<>();
    private final List<Finish> finishes = new ArrayList<>();
    private int scale = 1;

    private SheetArt() {}

    /** The sheet, the caller's to close; null when fewer than {@code least} sprites were found. */
    public static NativeImage compose(int width, int height, int least, Consumer<SheetArt> places) {
        SheetArt art = new SheetArt();
        try {
            places.accept(art);
            if (art.parts.size() < least) return null;
            art.scale = Math.max(1, Math.min(art.scale, LARGEST / Math.max(width, height)));
            NativeImage sheet = new NativeImage(NativeImage.Format.RGBA, width * art.scale, height * art.scale, true);
            for (Part part : art.parts) art.draw(sheet, part);
            for (Finish finish : art.finishes) finish.apply(sheet, art.scale);
            return sheet;
        } finally {
            for (Part part : art.parts) part.image.close();
        }
    }

    /** A sprite ({@code textures/gui/sprites/<name>.png}) at a place of the sheet; one this version of the game does not have leaves it empty. */
    public void put(String sprite, int x, int y) {
        put(sprite, x, y, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    /** {@link #put(String, int, int)}, no more than {@code maxWidth} x {@code maxHeight} of it. */
    public void put(String sprite, int x, int y, int maxWidth, int maxHeight) {
        NativeImage image = read(sprite);
        if (image == null) return;
        int[] size = size(sprite, image);
        parts.add(new Part(image, x, y, size[0], size[1], Math.min(size[0], maxWidth), Math.min(size[1], maxHeight)));
        scale = Math.max(scale, (image.getWidth() + size[0] - 1) / size[0]);
    }

    public void then(Finish finish) {
        finishes.add(finish);
    }

    private void draw(NativeImage sheet, Part p) {
        int w = p.width * scale, h = p.height * scale;
        // an animated sprite is a strip of frames, one below the other: its first
        int frame = Math.min(p.image.getHeight(), Math.max(1, p.image.getWidth() * p.height / p.width));
        for (int y = 0; y < p.copyHeight * scale && p.y * scale + y < sheet.getHeight(); y++) {
            for (int x = 0; x < p.copyWidth * scale && p.x * scale + x < sheet.getWidth(); x++) {
                sheet.setPixelRGBA(p.x * scale + x, p.y * scale + y, p.image.getPixelRGBA(x * p.image.getWidth() / w, y * frame / h));
            }
        }
    }

    /** The sprite as the chosen packs have it, or null. */
    public static NativeImage read(String sprite) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(file(sprite));
        if (resource.isEmpty()) return null;
        try (InputStream in = resource.get().open()) {
            return NativeImage.read(in);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Width and height of the sprite in the game's own pack; those of {@code image} for one the game does not ship. */
    public static int[] size(String sprite, NativeImage image) {
        var own = Minecraft.getInstance().getVanillaPackResources();
        var file = own == null ? null : own.getResource(PackType.CLIENT_RESOURCES, file(sprite));
        if (file != null) {
            try (InputStream in = file.get(); NativeImage vanilla = NativeImage.read(in)) {
                return new int[] {vanilla.getWidth(), vanilla.getHeight()};
            } catch (IOException | RuntimeException e) {
                // its size in the pack below
            }
        }
        return new int[] {image.getWidth(), image.getHeight()};
    }

    /** {@code image} at {@code width} x {@code height}, nearest pixel; the caller's to close. */
    public static NativeImage scaled(NativeImage image, int width, int height) {
        NativeImage out = new NativeImage(NativeImage.Format.RGBA, width, height, true);
        int frame = Math.min(image.getHeight(), Math.max(1, image.getWidth() * height / width));
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) out.setPixelRGBA(x, y, image.getPixelRGBA(x * image.getWidth() / width, y * frame / height));
        }
        return out;
    }

    private static ResourceLocation file(String sprite) {
        return ResourceLocation.withDefaultNamespace("textures/gui/sprites/" + sprite + ".png");
    }
}
