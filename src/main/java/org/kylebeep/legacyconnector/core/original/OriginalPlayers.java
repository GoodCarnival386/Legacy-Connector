package org.kylebeep.legacyconnector.core.original;

import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.slf4j.LoggerFactory;

/**
 * The mods' stacks players of an original world carry: wrapped when the file is read, before the game upgrades it ({@link OriginalStacks}), and hosted
 * when the player is loaded, which is when a server is there. A player saved in between still holds the originals.
 */
public final class OriginalPlayers {
    private OriginalPlayers() {}

    /** A {@code playerdata} file as read. */
    public static CompoundTag read(CompoundTag player) {
        OriginalIds ids = OriginalIds.current();
        if (ids != null && old(player)) OriginalStacks.wrap(player, ids);
        return player;
    }

    /** A {@code level.dat} as read, whose {@code Data.Player} the game upgrades next; the table is the file's own. */
    public static CompoundTag readLevel(CompoundTag root) {
        try {
            OriginalIds ids = OriginalIds.read(root);
            CompoundTag data = root.getCompound("Data");
            if (ids != null && old(data) && data.contains("Player", Tag.TAG_COMPOUND)) OriginalStacks.wrap(data.get("Player"), ids);
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector/OriginalWorld").error("The player in level.dat of the original world cannot be read", e);
        }
        return root;
    }

    private static boolean old(CompoundTag tag) {
        return !tag.contains("DataVersion", Tag.TAG_ANY_NUMERIC) || tag.getInt("DataVersion") <= OriginalIds.LAST_VERSION;
    }

    /** A player about to be loaded, upgraded by now: its stand-ins become the hosted stacks, in place. */
    public static void load(CompoundTag player, HolderLookup.Provider registries) {
        OriginalIds ids = OriginalIds.current();
        if (ids == null) return;
        List<CompoundTag> unplaced = OriginalStacks.unwrap(player, ids, stack -> OriginalStacks.host(stack, ids, registries));
        if (!unplaced.isEmpty()) {
            LoggerFactory.getLogger("LegacyConnector/OriginalWorld").warn("{} stacks of a player have no mod here; the world's backup has them: {}", unplaced.size(), unplaced);
        }
    }
}
