package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityList;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.datafix.DataFixer;
import legacyconnector.v1_12_2.net.minecraft.util.datafix.FixTypes;
import legacyconnector.v1_12_2.net.minecraftforge.common.util.CompoundDataFixer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.kylebeep.legacyconnector.core.original.OriginalIds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Where mods' data fixes meet saved data. Called from chunk threads, as the original's were. Nothing here changes the compound it is given, and
 * nothing here throws: what cannot be fixed is handed back as it was.
 */
public final class DataFix1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/DataFix");
    private static final AtomicInteger FAILURES = new AtomicInteger();
    private static final String VERSIONS = CompoundDataFixer.VERSIONS;

    private DataFix1122() {}

    /** The layer's own save of a tile entity or entity: writes the versions the data was written with. */
    public static void stamp(CompoundTag saved) {
        stamp(CompoundDataFixer.INSTANCE, saved);
    }

    static void stamp(CompoundDataFixer fixer, CompoundTag saved) {
        if (fixer.mcc$active()) fixer.writeVersionData(new NBTTagCompound(saved));
    }

    /**
     * A host made from original data that was set aside: it has the versions recorded with that data. Without any, no fix has run over it yet, which an
     * empty record says (no record at all would mean current).
     */
    static void asOf(CompoundTag hosted, CompoundTag kept) {
        hosted.put(VERSIONS, kept.getCompound(VERSIONS).copy());
        hosted.getCompound("legacy").remove(VERSIONS);
    }

    /**
     * {@code level.dat} as it is about to be written: Forge's place is {@code Data}. Only one the modern game made is stamped: an original world's
     * that is only renamed keeps the versions its data was written with.
     */
    public static void stampLevel(CompoundTag root) {
        stampLevel(CompoundDataFixer.INSTANCE, root);
    }

    static void stampLevel(CompoundDataFixer fixer, CompoundTag root) {
        if (!fixer.mcc$active() || !root.contains("Data", Tag.TAG_COMPOUND)) return;
        CompoundTag data = root.getCompound("Data");
        if (data.getInt("DataVersion") > OriginalIds.LAST_VERSION) stamp(fixer, data);
    }

    /** A chunk, player or level data of the original game, before anything is taken out of it. Its own versions count; without them every fix runs. */
    public static CompoundTag original(FixTypes type, CompoundTag old) {
        return original(CompoundDataFixer.INSTANCE, type, old);
    }

    static CompoundTag original(CompoundDataFixer fixer, FixTypes type, CompoundTag old) {
        if (!fixer.mcc$active()) return old;
        return run(fixer, type, old);
    }

    /** A tile entity's data as the layer saved it under {@code holder}. */
    public static CompoundTag tile(CompoundTag legacy, CompoundTag holder) {
        return tile(CompoundDataFixer.INSTANCE, legacy, holder, TileEntityBridge1122::known);
    }

    /**
     * With versions: as the original. Without them (saved before the layer stamped) the data is current unless its id is one no mod registers any
     * more: running all fixes over current data is not safe (some move item damage into a tag and would reset it on a second run). Then only a
     * tile entity fix that gives it another id is taken, and nothing inside it is touched.
     */
    static CompoundTag tile(CompoundDataFixer fixer, CompoundTag legacy, CompoundTag holder, Predicate<String> registered) {
        if (!fixer.mcc$active() || OriginalIds.untold()) return legacy;
        if (holder.contains(VERSIONS, Tag.TAG_COMPOUND)) return versioned(fixer, FixTypes.BLOCK_ENTITY, legacy, legacy, holder);
        fixer.mcc$skippedUnstamped();
        try {
            String id = legacy.getString("id");
            if (id.isEmpty() || registered.test(id)) return legacy;
            return fixer.mcc$renamed(FixTypes.BLOCK_ENTITY, new NBTTagCompound(legacy)).mcc$modern();
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            failed(FixTypes.BLOCK_ENTITY, e);
            return legacy;
        }
    }

    /** A hosted entity's keys, as its reader is about to get them. */
    public static CompoundTag entity(CompoundTag saved, Entity legacy) {
        CompoundDataFixer fixer = CompoundDataFixer.INSTANCE;
        if (!fixer.mcc$active() || OriginalIds.untold()) return saved;
        try {
            var key = EntityList.getKey(legacy.getClass());
            return entity(fixer, saved, key == null ? null : key.toString());
        } catch (RuntimeException | LinkageError e) {
            failed(FixTypes.ENTITY, e);
            return saved;
        }
    }

    /** Entities saved without versions are left: their id is the current one, the host was chosen by it. */
    static CompoundTag entity(CompoundDataFixer fixer, CompoundTag saved, String legacyId) {
        if (!fixer.mcc$active() || OriginalIds.untold()) return saved;
        if (!saved.contains(VERSIONS, Tag.TAG_COMPOUND)) {
            fixer.mcc$skippedUnstamped();
            return saved;
        }
        if (legacyId == null) return saved;
        CompoundTag in = saved.copy();
        in.putString("id", legacyId);
        CompoundTag out = versioned(fixer, FixTypes.ENTITY, in, saved, saved);
        if (out == saved) return saved;
        // the id is the modern save's own; the host was chosen by it
        if (saved.contains("id")) out.put("id", saved.get("id").copy());
        else out.remove("id");
        return out;
    }

    /**
     * {@code data} fixed as of {@code holder}'s versions, with the two version keys as {@code data} had them; {@code unchanged} when there is
     * nothing to do or it failed.
     */
    private static CompoundTag versioned(CompoundDataFixer fixer, FixTypes type, CompoundTag data, CompoundTag unchanged, CompoundTag holder) {
        try {
            if (!fixer.mcc$outdated(new NBTTagCompound(holder))) return unchanged;
            CompoundTag in = data.copy();
            Tag hadVersion = in.get("DataVersion"), hadForge = in.get(VERSIONS);
            in.putInt("DataVersion", DataFixer.VERSION); // vanilla's part is the layer's own
            in.put(VERSIONS, holder.getCompound(VERSIONS).copy());
            CompoundTag out = run(fixer, type, in);
            if (out == in) return unchanged; // it failed, or there was no fix and no walker
            restore(out, "DataVersion", hadVersion);
            restore(out, VERSIONS, hadForge);
            return out;
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            failed(type, e);
            return unchanged;
        }
    }

    private static void restore(CompoundTag tag, String key, Tag had) {
        if (had == null) tag.remove(key);
        else tag.put(key, had);
    }

    /** Each fix that throws is dealt with by the fixer; this is for what goes wrong around them. */
    private static CompoundTag run(CompoundDataFixer fixer, FixTypes type, CompoundTag data) {
        try {
            return fixer.process(type, new NBTTagCompound(data)).mcc$modern();
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            failed(type, e);
            return data;
        }
    }

    private static void failed(FixTypes type, Throwable e) {
        if (FAILURES.incrementAndGet() <= 20) LOG.error("Mods' data fixes could not be run on {} data; it is left as it was", type, e);
    }
}
