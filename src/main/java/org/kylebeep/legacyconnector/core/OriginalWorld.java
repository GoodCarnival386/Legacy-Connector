package org.kylebeep.legacyconnector.core;

import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.slf4j.LoggerFactory;

/**
 * A world the original game with Forge wrote (1.12.2 and older): its {@code level.dat} holds FML's table of the mods' blocks and items. The layer
 * cannot convert such a world: the game's upgrade knows none of the mods' numbers, so their blocks become air, and items 1.7.10 saved by
 * number vanish (1.12.2 saved names, which can come over without their variant). Nothing
 * said so before the world was rewritten; now {@link WorldQuestion} asks first. Read only while {@code level.dat} is read.
 */
public final class OriginalWorld {
    /** The data version of 1.12.2, the newest game that wrote FML's table. */
    private static final int LAST_WITH_TABLE = 1343;

    private OriginalWorld() {}

    public static void onLevelRead(CompoundTag root) {
        try {
            Map<String, Integer> mods = contentByMod(root);
            if (!mods.isEmpty()) WorldQuestion.original(mods);
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector/MissingMappings").error("Reading what the original game saved in level.dat failed", e);
        }
    }

    /** Mod id to the number of its blocks and items the table names; empty for a world that this layer or the modern game has written. */
    static Map<String, Integer> contentByMod(CompoundTag root) {
        Map<String, Integer> out = new TreeMap<>();
        if (!root.contains("FML", Tag.TAG_COMPOUND)) return out;
        CompoundTag data = root.getCompound("Data"); // 1.7.10 wrote no DataVersion
        if (data.contains("DataVersion", Tag.TAG_ANY_NUMERIC) && data.getInt("DataVersion") > LAST_WITH_TABLE) return out;
        CompoundTag fml = root.getCompound("FML");
        // 1.7.x: ItemData, the name behind a character that says block or item
        ListTag items = fml.getList("ItemData", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) name(out, items.getCompound(i).getString("K"));
        // 1.8 to 1.12.2: one list per registry
        for (String registry : new String[] {"minecraft:blocks", "minecraft:items"}) {
            ListTag ids = fml.getCompound("Registries").getCompound(registry).getList("ids", Tag.TAG_COMPOUND);
            for (int i = 0; i < ids.size(); i++) name(out, ids.getCompound(i).getString("K"));
        }
        // 1.6.4 and older: numbers by mod
        ListTag old = fml.getList("ModItemData", Tag.TAG_COMPOUND);
        for (int i = 0; i < old.size(); i++) count(out, old.getCompound(i).getString("ModId"));
        return out;
    }

    private static void name(Map<String, Integer> out, String key) {
        if (!key.isEmpty() && key.charAt(0) < ' ') key = key.substring(1);
        int colon = key.indexOf(':');
        if (colon > 0) count(out, key.substring(0, colon));
    }

    private static void count(Map<String, Integer> out, String mod) {
        if (mod.isEmpty() || mod.equalsIgnoreCase("minecraft") || mod.equalsIgnoreCase("forge") || mod.equalsIgnoreCase("FML")) return;
        out.merge(mod, 1, Integer::sum);
    }
}
