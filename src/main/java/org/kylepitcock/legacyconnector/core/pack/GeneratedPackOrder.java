package org.kylepitcock.legacyconnector.core.pack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * The generated assets lie above the mods' own resources. The game keeps the order of the packs in options.txt and only adds the required packs
 * that are missing there, so a list with the generated pack at the bottom stayed that way in every start: the game then read the blockstate files
 * of the old jars instead of the translated ones, and the generated pack's filter, which hides those files, only works on packs below it.
 */
public final class GeneratedPackOrder {
    static final String ASSETS = "legacyconnector_legacy_assets";

    private GeneratedPackOrder() {}

    /** {@code packs} (lowest first) with the generated assets moved to just above the highest pack of the game and the mods; the same list when they are. */
    public static <T> List<T> aboveMods(List<T> packs, Function<T, String> id) {
        int own = -1;
        int mods = -1;
        for (int i = 0; i < packs.size(); i++) {
            String name = id.apply(packs.get(i));
            if (name.equals(ASSETS)) own = i;
            else if (name.equals("vanilla") || name.equals("mod_resources") || name.startsWith("mod/")) mods = i;
        }
        if (own < 0 || own > mods) return packs;
        List<T> out = new ArrayList<>(packs);
        T pack = out.remove(own);
        out.add(mods, pack); // the packs after it moved down by one
        return List.copyOf(out);
    }
}
