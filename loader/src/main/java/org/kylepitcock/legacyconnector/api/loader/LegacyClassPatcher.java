package org.kylepitcock.legacyconnector.api.loader;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;

/**
 * A change an addon makes to legacy mods' classes while Legacy Connector translates their jars (loader API 1.0). Use it for what the game-time
 * addon API cannot express: a fix or change inside one method of a legacy mod's own class. Prefer the addon API
 * ({@code org.kylepitcock.legacyconnector.api}) for everything else.
 *
 * <p><b>Found how.</b> Name the implementation in {@code META-INF/services/org.kylepitcock.legacyconnector.api.loader.LegacyClassPatcher} of a
 * jar in the {@code mods} folder itself (not a version subfolder). Legacy Connector's loader runs before any mod, so the jar is read by the
 * loader on its own: its patcher classes are loaded in a class loader of their own whose parent is the loader's, and may use only this
 * package, ASM and the JDK (not Minecraft, NeoForge or the addon's other classes). The same jar is still loaded as an ordinary mod
 * afterwards. Switch: {@code addons.classPatches=false} in {@code config/legacyconnector.properties} turns every patcher off;
 * {@code addons.classPatches.<id>=false} turns one off.
 *
 * <p><b>What a patch sees.</b> {@link #patch} gets each class of a legacy jar whose internal name is in {@link #targets}, after the jar was
 * remapped to the layer's names (Minecraft and Forge classes are the shim's, {@code legacyconnector/v1_7_10/net/minecraft/...}, with MCP
 * member names; the mod's own classes keep their names) and before the layer's own rewrites of that class. Calls a patch inserts into
 * {@code org/kylepitcock/...} classes are left as they are, so the patched code can call the addon's game-time classes (they must exist
 * when that code runs). A patch must check the whole shape it changes and leave the class untouched (return an empty list) when it is not
 * there, so another version of the mod is never half patched.
 *
 * <p><b>Cache.</b> The patcher jar's content is part of the translation cache key of every legacy jar that holds one of its targets, so a new
 * addon version re-translates those jars by itself.
 */
public interface LegacyClassPatcher {
    /** Loader API version this interface belongs to. */
    String API_VERSION = "1.0";

    /** Short id ({@code [a-z0-9_]+}), unique per patcher: report lines and the switch {@code addons.classPatches.<id>} use it. */
    String id();

    /**
     * Called once per launch before {@link #targets} with the game directory (where {@code config/} and {@code mods/} are), for a patcher
     * that reads its addon's own config file to decide whether it runs (answer no targets then).
     */
    default void configure(java.nio.file.Path gameDirectory) {}

    /**
     * The classes (internal names, {@code a/b/C}) this patcher changes in legacy jars of a Minecraft version ({@code "1.7.10"}, {@code "1.12.2"},
     * {@code "1.6.4"}, ...: the version folder the jar was in). Asked once per version and launch; empty: none.
     */
    Set<String> targets(String minecraftVersion);

    /**
     * Changes the class. Returns one line per change for {@code logs/legacyconnector-report.txt} (empty: unchanged). An exception skips this
     * patcher for this class (logged) and keeps the class as it was before the call.
     */
    List<String> patch(ClassNode node, String minecraftVersion);
}
