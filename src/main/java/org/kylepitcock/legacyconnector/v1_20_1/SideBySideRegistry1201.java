package org.kylepitcock.legacyconnector.v1_20_1;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A side-by-side library copy ({@code cucumber_l1201} beside the native {@code cucumber}) is there for its classes; the native build owns the game
 * content. The copy's code still registers its entries under the native mod's namespace (its {@code MOD_ID} constant), and whichever comes first wins:
 * when the copy registers first, the native build's own registration fails with "Adding duplicate key" and the whole start stops. Entries a copy
 * registers in the namespace of its installed native build are left out (its holders then find the native build's entries under the same name).
 */
public final class SideBySideRegistry1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Registry");
    private static final String SUFFIX = "_l1201";
    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    private SideBySideRegistry1201() {}

    /** Whether the active mod is a side-by-side copy registering {@code id} in its native build's namespace. */
    public static boolean leaveOut(ResourceLocation id) {
        if (id == null) return false;
        String copy;
        try {
            ModContainer c = ModLoadingContext.get().getActiveContainer();
            if (c == null) return false;
            copy = c.getModId();
        } catch (RuntimeException e) {
            return false;
        }
        if (!copy.endsWith(SUFFIX)) return false;
        String nativeId = copy.substring(0, copy.length() - SUFFIX.length());
        if (!id.getNamespace().equals(nativeId) || !ModList.get().isLoaded(nativeId) || Forge1201Runtime.modIds().contains(nativeId)) return false;
        if (LOGGED.add(copy)) {
            LOG.info("Legacy Connector: side-by-side copy {} registers entries of its native build's namespace ({} first); the native build's entries are kept",
                    copy, id);
        }
        return true;
    }
}
