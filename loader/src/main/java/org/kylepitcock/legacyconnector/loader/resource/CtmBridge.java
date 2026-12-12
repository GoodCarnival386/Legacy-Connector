package org.kylepitcock.legacyconnector.loader.resource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

/**
 * The 1.12 Connected Textures Mod keeps its settings in a texture's {@code .png.mcmeta} ({@code "ctm": {"type": ..., "extra": {...}}})
 * and its own model loader picks the tile. Without that loader the block atlas stitches the whole sheet of a {@code random} or
 * {@code pattern} texture (Chisel's 48x48 "bricks-chaotic" is nine variants) as one sprite and squeezes it onto a face. This bridge does
 * what the modern equivalent expects: the sprite becomes the sheet's first tile, and every tile is written as a numbered image beside an
 * OptiFine-format {@code .properties} file under {@code optifine/ctm}, which Continuity (the modern connected textures mod) reads:
 * {@code random} sheets with {@code method=random}, {@code pattern} sheets with {@code method=repeat}. Without Continuity the first tile
 * shows and the properties are never read. Other CTM types keep their plain 16x16 sprite.
 */
final class CtmBridge {
    private static final Pattern TEXTURE = Pattern.compile("assets/([^/]+)/textures/(blocks?)/(.+)[.]png([.]mcmeta)?");

    private record Sheet(String namespace, String folder, String path, byte[] png, byte[] meta) {}

    private final Map<String, byte[]> pngs = new LinkedHashMap<>();
    private final Map<String, byte[]> metas = new LinkedHashMap<>();

    /** Records a block texture or its .mcmeta (the file is still written as it is; {@link #apply} replaces what it converts). */
    void offer(String modernPath, byte[] data) {
        Matcher m = TEXTURE.matcher(modernPath);
        if (!m.matches()) return;
        if (m.group(4) != null) metas.put(modernPath.substring(0, modernPath.length() - ".mcmeta".length()), data);
        else pngs.put(modernPath, data);
    }

    void apply(Map<String, byte[]> output) {
        for (var meta : metas.entrySet()) {
            byte[] png = pngs.get(meta.getKey());
            Matcher m = TEXTURE.matcher(meta.getKey());
            if (png == null || !m.matches()) continue;
            try {
                convert(new Sheet(m.group(1), m.group(2), m.group(3), png, meta.getValue()), pngs, output);
            } catch (IOException | RuntimeException e) {
                // a texture this cannot slice keeps its sheet
            }
        }
    }

    private static void convert(Sheet sheet, Map<String, byte[]> pngsOf, Map<String, byte[]> output) throws IOException {
        JsonElement root = JsonParser.parseString(new String(sheet.meta(), StandardCharsets.UTF_8));
        if (!root.isJsonObject() || !root.getAsJsonObject().has("ctm") || !root.getAsJsonObject().get("ctm").isJsonObject()) return;
        JsonObject ctm = root.getAsJsonObject().getAsJsonObject("ctm");
        if (!ctm.has("type") || !ctm.get("type").isJsonPrimitive()) return;
        String type = ctm.get("type").getAsString().toLowerCase(java.util.Locale.ROOT);
        if (type.equals("ctm")) {
            convertCompact(sheet, ctm, pngsOf, output);
            return;
        }
        boolean random = type.equals("random") || type.equals("r");
        if (!random && !type.equals("pattern")) return;
        int size = ctm.has("extra") && ctm.get("extra").isJsonObject() && ctm.getAsJsonObject("extra").has("size")
                ? ctm.getAsJsonObject("extra").get("size").getAsInt() : (random ? 2 : 0);
        if (size < 2 || size > 8) return;
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(sheet.png()));
        if (image == null || image.getWidth() != image.getHeight() || image.getWidth() % size != 0) return;
        int tile = image.getWidth() / size;
        String dir = "assets/minecraft/optifine/ctm/legacyconnector/" + sheet.namespace() + "/" + sheet.folder() + "_" + sheet.path().replace('/', '_');
        StringBuilder tiles = new StringBuilder();
        for (int i = 0; i < size * size; i++) {
            BufferedImage part = image.getSubimage((i % size) * tile, (i / size) * tile, tile, tile);
            BufferedImage copy = new BufferedImage(tile, tile, BufferedImage.TYPE_INT_ARGB);
            copy.getGraphics().drawImage(part, 0, 0, null);
            output.put(dir + "/" + i + ".png", write(copy));
            if (i == 0) {
                // the sprite itself: the first tile (an animation next to it would no longer fit the sheet, so only static sheets are cut)
                if (output.containsKey("assets/" + sheet.namespace() + "/textures/" + sheet.folder() + "/" + sheet.path() + ".png.mcmeta")
                        && new String(output.get("assets/" + sheet.namespace() + "/textures/" + sheet.folder() + "/" + sheet.path() + ".png.mcmeta"),
                                StandardCharsets.UTF_8).contains("\"animation\"")) return;
                output.put("assets/" + sheet.namespace() + "/textures/" + sheet.folder() + "/" + sheet.path() + ".png", write(copy));
            }
        }
        StringBuilder props = new StringBuilder();
        props.append("method=").append(random ? "random" : "repeat").append('\n');
        props.append("tiles=0-").append(size * size - 1).append('\n');
        props.append("matchTiles=").append(sheet.namespace()).append(':').append(sheet.folder()).append('/').append(sheet.path()).append('\n');
        if (!random) props.append("width=").append(size).append("\nheight=").append(size).append('\n');
        else props.append("symmetry=none\n");
        output.put(dir + "/ctm.properties", props.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] write(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    // Quadrant order of the CTM mod's sheet: bottom-left, bottom-right, top-right, top-left; the cell (4x4 grid) each state takes per quadrant
    private static final int[] FULL = {4, 5, 1, 0};
    private static final int[] VERTICAL = {6, 7, 3, 2};
    private static final int[] HORIZONTAL = {12, 13, 9, 8};
    private static final int[] INNER = {14, 15, 11, 10};
    /** Destination of each quadrant in a tile (column, row): bottom-left, bottom-right, top-right, top-left. */
    private static final int[][] QUADRANT = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};

    /**
     * The CTM mod's {@code ctm} type: the sprite is the unconnected tile and a second sheet ({@code extra} texture, 2x2 tiles) holds sixteen
     * quarter pieces: for each quadrant the cell where it is joined on both sides with the diagonal joined (FULL), only vertically,
     * only horizontally, or on both sides but not the diagonal (INNER). Continuity's {@code ctm_compact} takes five tiles that show one such
     * state in all four quadrants (0 unconnected, 1 full, 2 vertical, 3 horizontal, 4 inner corner), so those are cut out here.
     */
    private static void convertCompact(Sheet sheet, JsonObject ctm, Map<String, byte[]> pngsOf, Map<String, byte[]> output) throws IOException {
        if (!ctm.has("textures") || !ctm.get("textures").isJsonArray() || ctm.getAsJsonArray("textures").isEmpty()) return;
        String ref = ctm.getAsJsonArray("textures").get(0).getAsString();
        int colon = ref.indexOf(':');
        String ns = colon < 0 ? sheet.namespace() : ref.substring(0, colon);
        String rest = colon < 0 ? ref : ref.substring(colon + 1);
        int slash = rest.indexOf('/');
        if (slash < 0) return;
        String sub = rest.substring(slash + 1);
        byte[] extraPng = null;
        for (String folder : new String[] {rest.substring(0, slash), "block", "blocks"}) {
            extraPng = pngsOf.get("assets/" + ns + "/textures/" + folder + "/" + sub + ".png");
            if (extraPng != null) break;
        }
        if (extraPng == null) return;
        BufferedImage extra = ImageIO.read(new ByteArrayInputStream(extraPng));
        BufferedImage base = ImageIO.read(new ByteArrayInputStream(sheet.png()));
        if (extra == null || base == null || extra.getWidth() != extra.getHeight() || extra.getWidth() % 4 != 0 || extra.getHeight() < 4) return;
        int piece = extra.getWidth() / 4;
        int tile = piece * 2;
        // the base sprite may use another resolution than the sheet: scale it (nearest) to the tile size
        BufferedImage baseTile = new BufferedImage(tile, tile, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < tile; x++) {
            for (int y = 0; y < tile; y++) baseTile.setRGB(x, y, base.getRGB(x * base.getWidth() / tile, y * base.getHeight() / tile));
        }
        int[][] states = {null, FULL, VERTICAL, HORIZONTAL, INNER};
        String dir = "assets/minecraft/optifine/ctm/legacyconnector/" + sheet.namespace() + "/" + sheet.folder() + "_" + sheet.path().replace('/', '_');
        for (int t = 0; t < 5; t++) {
            BufferedImage out = new BufferedImage(tile, tile, BufferedImage.TYPE_INT_ARGB);
            for (int q = 0; q < 4; q++) {
                int dx = QUADRANT[q][0] * piece, dy = QUADRANT[q][1] * piece;
                BufferedImage src = states[t] == null ? baseTile : extra;
                int sx = states[t] == null ? dx : (states[t][q] % 4) * piece;
                int sy = states[t] == null ? dy : (states[t][q] / 4) * piece;
                for (int x = 0; x < piece; x++) for (int y = 0; y < piece; y++) out.setRGB(dx + x, dy + y, src.getRGB(sx + x, sy + y));
            }
            output.put(dir + "/" + t + ".png", write(out));
        }
        String props = "method=ctm_compact\ntiles=0-4\nmatchTiles=" + sheet.namespace() + ':' + sheet.folder() + '/' + sheet.path() + "\n";
        output.put(dir + "/ctm.properties", props.getBytes(StandardCharsets.UTF_8));
    }
}
