package org.kylebeep.legacyconnector.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Saved data a mod's object failed to read. The old Forge let the exception out: the stack, entity or block entity was not loaded, and its data stayed in
 * the file. Here the owner lives on, and saving it would write the little the object holds over all it had. So the data is kept, and written again, until
 * the object holds something else than right after it had failed.
 */
public final class UnreadData {
    /** What was to be read, and what the object wrote after it had failed (null when it could not). */
    private record Failure(Tag saved, Tag now) {}

    private Map<Object, Failure> failures;

    /** Lets the object {@code key} read {@code saved}. Returns its exception, or null. */
    public Throwable read(Object key, Tag saved, Runnable read, Supplier<Tag> write) {
        Tag before = saved.copy(); // the object may take parts out of it before it fails
        try {
            read.run();
        } catch (RuntimeException | LinkageError e) {
            Tag now = null;
            try {
                now = write.get();
            } catch (RuntimeException | LinkageError ignored) {
                // it cannot save either
            }
            failed(key, before, now == null ? null : now.copy());
            return e;
        }
        if (failures != null) failures.remove(key);
        return null;
    }

    /** What to save for the object {@code key}. */
    public Tag write(Object key, Supplier<Tag> write) {
        Failure f = failures == null ? null : failures.get(key);
        if (f == null) return write.get();
        Tag now;
        try {
            now = write.get();
        } catch (RuntimeException | LinkageError e) {
            return f.saved.copy();
        }
        if (Objects.equals(now, f.now)) return f.saved.copy();
        failures.remove(key);
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/SavedData").warn("{} could not read its saved data and holds something new now, which replaces it", key);
        return now;
    }

    /** {@link #read} for an object that reads keys of its own from a tag it shares with others: those it writes are its own. */
    public Throwable readShared(Object key, CompoundTag tag, Runnable read, Consumer<CompoundTag> write) {
        try {
            read.run();
        } catch (RuntimeException | LinkageError e) {
            CompoundTag now = new CompoundTag();
            try {
                write.accept(now);
            } catch (RuntimeException | LinkageError ignored) {
                return e; // it cannot save either: which keys are its own is not known
            }
            CompoundTag saved = now.copy();
            for (String k : now.getAllKeys()) if (tag.contains(k)) saved.put(k, tag.get(k).copy());
            failed(key, saved, now.copy());
            return e;
        }
        if (failures != null) failures.remove(key);
        return null;
    }

    /** {@link #write} for such an object, into the shared tag. */
    public void writeShared(Object key, CompoundTag tag, Consumer<CompoundTag> write) {
        if (failures == null || !failures.containsKey(key)) {
            write.accept(tag);
            return;
        }
        CompoundTag data = (CompoundTag) write(key, () -> {
            CompoundTag own = new CompoundTag();
            write.accept(own);
            return own;
        });
        for (String k : data.getAllKeys()) tag.put(k, data.get(k));
    }

    private void failed(Object key, Tag saved, Tag now) {
        if (failures == null) failures = new HashMap<>();
        failures.put(key, new Failure(saved, now));
    }
}
