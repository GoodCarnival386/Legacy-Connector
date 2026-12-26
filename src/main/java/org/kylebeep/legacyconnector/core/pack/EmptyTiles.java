package org.kylebeep.legacyconnector.core.pack;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

/**
 * The see-through tiles of a 1.4.7 and older sprite sheet. The loader cuts a sheet into one file per tile and leaves the fully transparent ones out; a
 * mod that draws one anyway (Thaumic Bees: an empty capsule is the empty liquid's tile with the capsule over it, two render passes) drew nothing there,
 * not the missing texture (#721). A model that names such a tile gets an empty picture for it.
 */
public final class EmptyTiles {
    private EmptyTiles() {}

    private static final String FOLDER = "assets/legacy147/textures/blocks/";
    private static final Pattern TILE = Pattern.compile("legacy147:blocks/([^/]+)/([0-9]{1,3})");

    private static volatile byte[] picture;

    /**
     * The file to give an empty picture for the texture a model names, or null: {@code texture} is a tile of a sheet of which {@code shipped} (the asset
     * paths the mods bring) holds other tiles but not this one.
     */
    public static String missing(String texture, Collection<String> shipped) {
        Matcher m = TILE.matcher(texture);
        if (!m.matches() || Integer.parseInt(m.group(2)) > 255) return null;
        String sheet = FOLDER + m.group(1) + "/", file = sheet + m.group(2) + ".png";
        if (shipped.contains(file) || shipped.stream().noneMatch(p -> p.startsWith(sheet))) return null;
        return file;
    }

    /** A transparent 16x16 PNG. */
    public static byte[] picture() {
        byte[] out = picture;
        if (out == null) {
            try {
                ByteArrayOutputStream png = new ByteArrayOutputStream();
                ImageIO.write(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), "png", png);
                picture = out = png.toByteArray();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return out;
    }
}
