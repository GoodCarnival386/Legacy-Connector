package org.kylebeep.legacyconnector.core.numbers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.core.LegacyPlatform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Keeps the numbers of old blocks and items in the world. Forge wrote the list of names and numbers into {@code level.dat}, put it back into use when the
 * world was opened and sent it to every client that joined; when the world was left, the numbers of the game's start came back.
 *
 * <p>The numbers are in the file before any chunk uses them: the game reads {@code level.dat} ({@link #onLevelRead}), and writes it once more
 * before it starts the server ({@code Minecraft.doWorldLoad}, {@code server.Main}), which is also when a new world gets its table ({@link #onLevelWrite}).
 */
public final class SavedNumbers {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Numbers");
    static final String KEY = "legacyconnector_numbers";
    /** A table that could not be read stays in the file under this name. */
    static final String UNREADABLE = KEY + "_unreadable";

    /** An old version's numbers. */
    public interface Lane {
        String version();

        /** Finished tables by name ("block", "item"); {@code saved} has none of a name the world does not know. */
        Map<String, WorldNumbers> build(Map<String, WorldNumbers.Saved> saved, boolean older);

        /** Puts the tables into use, all at once; null: the numbers of the start. {@code tell}: the mods are told, as Forge did after each change. */
        void use(Map<String, WorldNumbers> tables, boolean tell);

        /** Tables that grow while the world is open, by name: what they hold now. They are saved with the others and come back in {@link #build}. */
        default Map<String, Map<String, Integer>> growing() {
            return Map.of();
        }
    }

    static Supplier<List<Lane>> lanes = SavedNumbers::ofPlatforms;
    /** What the open world (or the server we are on) says; null while there is none. */
    private static CompoundTag current;
    private static final CompoundTag UNREAD = new CompoundTag();
    private static boolean remote;
    /** The {@code level.dat} of the world {@link #current} belongs to. */
    private static Path file;

    private SavedNumbers() {}

    private static List<Lane> ofPlatforms() {
        List<Lane> out = new ArrayList<>();
        for (LegacyPlatform p : LegacyMods.platforms()) {
            List<? extends Lane> lane = p.savedNumbers();
            out.addAll(lane);
        }
        return out;
    }

    // ------------------------------------------------------------------ the world's file

    public static synchronized void onLevelRead(CompoundTag root, Path levelDat) {
        forget();
        file = levelDat;
        for (String key : root.getAllKeys()) if (key.startsWith(UNREADABLE)) UNREAD.put(key, root.get(key).copy());
        CompoundTag saved = new CompoundTag();
        boolean older = !root.contains(KEY);
        if (!older) {
            try {
                saved = check(root.get(KEY));
            } catch (RuntimeException e) {
                String keep = UNREADABLE;
                for (int n = 2; UNREAD.contains(keep); n++) keep = UNREADABLE + n;
                UNREAD.put(keep, root.get(KEY).copy());
                older = true;
                LOG.error("The numbers of old blocks and items saved with this world cannot be read ({}). They get the numbers of this start, so things mods saved by"
                        + " number may be others now. The unreadable list stays in level.dat as {}", e.getMessage(), keep);
            }
        }
        open(saved, older);
    }

    private static boolean initialized(CompoundTag root) {
        CompoundTag data = root.getCompound("Data");
        return !data.contains("initialized") || data.getBoolean("initialized"); // as the game reads it
    }

    /** The game writes a world's file: the open one's, a new one's, or one it did not open (rename, "Optimize World"), which keeps what it has. */
    public static synchronized void onLevelWrite(CompoundTag root, Path levelDat) {
        if (!root.contains("Data") || root.contains(KEY)) return;
        if (current == null || remote || !levelDat.equals(file)) {
            if (Files.exists(levelDat) || initialized(root)) {
                keep(root, levelDat);
                return;
            }
            forget(); // a new world: written before its server starts
            file = levelDat;
            open(new CompoundTag(), false);
        }
        if (!current.isEmpty()) root.put(KEY, whole()); // only written to disk, never changed
        written = grown();
        for (String key : UNREAD.getAllKeys()) root.put(key, UNREAD.get(key));
    }

    private static void keep(CompoundTag root, Path levelDat) {
        if (!Files.isRegularFile(levelDat)) return;
        try {
            CompoundTag before = NbtIo.readCompressed(levelDat, NbtAccounter.unlimitedHeap());
            for (String key : before.getAllKeys()) if (key.startsWith(KEY)) root.put(key, before.get(key));
        } catch (IOException | RuntimeException e) {
            LOG.error("The numbers of old blocks and items in {} cannot be read and are lost", levelDat, e);
        }
    }

    public static synchronized void onServerStopped() {
        if (current == null || remote) return;
        close();
    }

    // ------------------------------------------------------------------ the server we join

    /** What a joining client is sent; empty without old mods. */
    public static synchronized CompoundTag toSend() {
        return current == null || remote ? new CompoundTag() : whole();
    }

    public static synchronized void onServersTable(CompoundTag table) {
        CompoundTag saved = check(table);
        forget();
        remote = true;
        open(saved, false);
    }

    /** In a world. {@code own}: of this game, not of a server elsewhere. */
    public static synchronized void onJoined(boolean own) {
        if (own || remote) return;
        if (current != null) close(); // of a world that was read but not opened
        if (!lanes.get().isEmpty()) LOG.info("The server sent no numbers of old blocks and items: those of this game's start are used");
    }

    /** Left the server, or never got in. */
    public static synchronized void onLeft() {
        if (remote) close();
    }

    public static synchronized boolean fromServer() {
        return remote;
    }

    /** Modern registry places changed (the client took over the server's registries, or its own again): the same numbers, found by the new places. */
    public static synchronized void onPlacesChanged() {
        CompoundTag all = current == null ? null : whole();
        for (Lane lane : lanes.get()) lane.use(all == null ? null : lane.build(read(all.getCompound(lane.version())), false), false);
    }

    // ------------------------------------------------------------------ what grows

    private static int written;

    /** {@link #current} with what the growing tables hold now; {@link #current} itself is never changed (another thread may be writing it). */
    private static CompoundTag whole() {
        CompoundTag out = current;
        for (Lane lane : lanes.get()) {
            var growing = lane.growing();
            if (growing.isEmpty()) continue;
            if (out == current) out = shallow(current);
            CompoundTag version = shallow(out.getCompound(lane.version()));
            growing.forEach((name, numbers) -> {
                CompoundTag t = new CompoundTag();
                t.put("numbers", tag(numbers));
                version.put(name, t);
            });
            out.put(lane.version(), version);
        }
        return out;
    }

    private static CompoundTag shallow(CompoundTag tag) {
        CompoundTag out = new CompoundTag();
        for (String key : tag.getAllKeys()) out.put(key, tag.get(key));
        return out;
    }

    private static int grown() {
        int n = 0;
        for (Lane lane : lanes.get()) for (var t : lane.growing().values()) n += t.size();
        return n;
    }

    /** Whether the open world's file lacks something a chunk may be saved with soon. */
    public static synchronized boolean unwritten() {
        return current != null && !remote && grown() != written;
    }

    // ------------------------------------------------------------------ both

    private static void forget() {
        current = null;
        remote = false;
        file = null;
        for (String key : List.copyOf(UNREAD.getAllKeys())) UNREAD.remove(key);
    }

    private static void close() {
        forget();
        for (Lane lane : lanes.get()) lane.use(null, true);
    }

    private static void open(CompoundTag saved, boolean older) {
        CompoundTag out = saved.copy(); // a version none of whose mods are here now keeps its table
        Map<Lane, Map<String, WorldNumbers>> ready = new LinkedHashMap<>();
        for (Lane lane : lanes.get()) {
            String version = lane.version();
            Map<String, WorldNumbers> tables = lane.build(read(saved.getCompound(version)), older || !saved.contains(version) && !saved.isEmpty());
            CompoundTag all = new CompoundTag();
            tables.forEach((name, table) -> {
                CompoundTag t = new CompoundTag();
                t.put("numbers", tag(table.saved().numbers()));
                if (!table.saved().also().isEmpty()) t.put("also", tag(table.saved().also()));
                all.put(name, t);
                if (table.over() > 0) LOG.info("{} {} numbers: {} did not fit into the old game's range and are above it; mods that keep a number in a short"
                        + " and ask whether it is above 0 do not find those", version, name, table.over());
                if (!table.refused().isEmpty()) LOG.error("{} {} numbers of this world that are given twice or are none, given anew: {}", version, name, table.refused());
            });
            out.put(version, all);
            ready.put(lane, tables);
        }
        current = out;
        ready.forEach((lane, tables) -> lane.use(tables, true));
    }

    private static CompoundTag tag(Map<String, Integer> numbers) {
        CompoundTag out = new CompoundTag();
        numbers.forEach(out::putInt);
        return out;
    }

    private static Map<String, WorldNumbers.Saved> read(CompoundTag version) {
        Map<String, WorldNumbers.Saved> out = new LinkedHashMap<>();
        for (String name : version.getAllKeys()) {
            CompoundTag t = version.getCompound(name);
            out.put(name, new WorldNumbers.Saved(numbers(t.getCompound("numbers")), numbers(t.getCompound("also"))));
        }
        return out;
    }

    /** By number: the tag has no order, and who comes first gets a number that is there twice. */
    private static Map<String, Integer> numbers(CompoundTag tag) {
        Map<String, Integer> out = new LinkedHashMap<>();
        tag.getAllKeys().stream().sorted(java.util.Comparator.<String>comparingInt(tag::getInt).thenComparing(k -> k)).forEach(k -> out.put(k, tag.getInt(k)));
        return out;
    }

    private static CompoundTag check(Tag table) {
        for (String version : compound(table, "the list").getAllKeys()) {
            CompoundTag tables = compound(((CompoundTag) table).get(version), version);
            for (String name : tables.getAllKeys()) {
                CompoundTag t = compound(tables.get(name), version + " " + name);
                if (!t.contains("numbers")) throw new IllegalArgumentException(version + " " + name + " has no numbers");
                for (String part : t.getAllKeys()) {
                    CompoundTag numbers = compound(t.get(part), version + " " + name + " " + part);
                    for (String key : numbers.getAllKeys()) if (!(numbers.get(key) instanceof NumericTag)) throw new IllegalArgumentException(key + " has no number");
                }
            }
        }
        return ((CompoundTag) table).copy();
    }

    private static CompoundTag compound(Tag tag, String what) {
        if (tag instanceof CompoundTag c) return c;
        throw new IllegalArgumentException(what + " is no compound");
    }

    /** For tests. */
    static synchronized void resetForTest() {
        forget();
        lanes = SavedNumbers::ofPlatforms;
    }
}
