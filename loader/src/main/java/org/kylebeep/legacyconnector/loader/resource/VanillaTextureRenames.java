package org.kylebeep.legacyconnector.loader.resource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Vanilla texture paths of 1.12 ({@code blocks/dirt}, {@code items/dye_powder_blue}) as 1.21.1 names them. The folders became
 * {@code block/} and {@code item/} and about 400 basenames were renamed by the 1.13 flattening; the table is
 * {@code legacyconnector/resource/vanilla-texture-renames.tsv} (block and item names are kept apart: only the block
 * {@code brick} became {@code bricks}). The runtime mod has an identical copy of this class ({@code VanillaTextures1122}) that reads the same file.
 */
public final class VanillaTextureRenames {
    private static final String RESOURCE = "/legacyconnector/resource/vanilla-texture-renames.tsv";
    /** "block/old" or "item/old" to the new basename path. */
    private static final Map<String, String> RENAMES = new HashMap<>();

    static {
        try (InputStream in = VanillaTextureRenames.class.getResourceAsStream(RESOURCE)) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = r.readLine()) != null; ) {
                    if (line.isEmpty() || line.charAt(0) == '#') continue;
                    String[] f = line.split("\t");
                    if (f.length >= 3 && (f[0].equals("block") || f[0].equals("item"))) RENAMES.put(f[0] + "/" + f[1], f[0] + "/" + f[2]);
                }
            }
        } catch (IOException ignored) {
            // a missing table only leaves the folder move
        }
    }

    private VanillaTextureRenames() {}

    /** The 1.21.1 textures the older games had not: path to the release that brought it (1.8: missing in 1.7.10, 1.13: missing in 1.12.2 too). */
    private static final class Added {
        static final Map<String, String> SINCE = new HashMap<>();

        static {
            try (InputStream in = VanillaTextureRenames.class.getResourceAsStream("/legacyconnector/resource/vanilla-textures-added.tsv")) {
                if (in != null) {
                    for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                        int tab = line.indexOf('\t');
                        if (tab > 0 && line.charAt(0) != '#') SINCE.put(line.substring(tab + 1), line.substring(0, tab));
                    }
                }
            } catch (IOException ignored) {
                // without the table the mods' files win, as before
            }
        }
    }

    /**
     * Whether the game has a texture of this 1.21.1 path ({@code block/jungle_door_top}, no extension) that it did not have in 1.7.10
     * ({@code before18}) or in 1.12.2.
     */
    public static boolean addedLater(String path, boolean before18) {
        String since = Added.SINCE.get(path);
        return since != null && (before18 || since.equals("1.13"));
    }

    /** The 1.21.1 path of a vanilla texture path without namespace or extension. */
    public static String modern(String path) {
        if (path.startsWith("blocks/")) path = "block/" + path.substring("blocks/".length());
        else if (path.startsWith("items/")) path = "item/" + path.substring("items/".length());
        String renamed = RENAMES.get(path);
        return renamed != null ? renamed : path;
    }
}
