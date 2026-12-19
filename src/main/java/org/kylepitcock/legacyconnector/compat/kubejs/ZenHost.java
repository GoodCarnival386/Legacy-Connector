package org.kylepitcock.legacyconnector.compat.kubejs;

import java.util.List;

/**
 * What translated ZenScript asks of the game: item and ore lookups, loaded mods, liquids and the log. {@link GameZenHost} answers from the
 * running game; tests pass a fake, so the runtime ({@link LegacyZen}, {@link Z} and the values) runs without Minecraft.
 */
public interface ZenHost {
    /** An item a lookup returned: the script name ({@code mod:name}, a legacy or a modern id) and metadata. */
    record ItemRef(String name, int meta) {}

    /** The modern item id of {@code name}/{@code meta} as a script of {@code version} names it, or null when nothing has that name. */
    String modernItemId(String version, String name, int meta);

    /** The item tag (as {@code namespace:path}) an ore dictionary name stands for. */
    String oreTag(String ore);

    /** The items an ore dictionary name holds now (the legacy ore dictionary, then the bound tag). */
    List<ItemRef> oreItems(String version, String ore);

    /**
     * A property of an item: {@code displayName}, {@code name} (translation key), {@code maxStackSize}, {@code maxDamage},
     * {@code damageable}, {@code ores} (list of ore names). Null when unknown.
     */
    Object itemProperty(String version, String name, int meta, String property);

    /** Items whose registry name matches {@code regex}. */
    List<ItemRef> itemsByRegex(String regex);

    /** True when a mod with this id is loaded (a legacy mod of any version, or a modern mod). */
    boolean modLoaded(String id);

    /** The ids of the loaded mods, legacy and modern. */
    List<String> loadedMods();

    /** True when a liquid of that name exists (legacy fluid name or modern id). */
    boolean liquidExists(String name);

    /** {@code info}, {@code warn} or {@code error}. */
    void log(String level, String message);
}
