package org.kylepitcock.legacyconnector.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MissingMappings1201;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Blocks and items a world was saved with that its legacy mods (1.7.10 to 1.12.2) do not register any more. FML kept the names in {@code level.dat} and asked
 * the mods when the world was opened ({@code FMLMissingMappingsEvent}, 1.12 {@code RegistryEvent.MissingMappings}); a renamed block or item stayed in the world.
 *
 * <p>Here {@code level.dat} gets the modern id, the mod's own name and the subtype of every block and item of a legacy mod. On opening a world the names
 * that are gone are handed to the platform of their version ({@link Lane#ask}), once per legacy name as in FML, and what the mods answer becomes a registry
 * alias of every subtype (see {@link MissingMappings1201}, which does the same for the in-place versions). The aliases are saved and leave with the world.</p>
 */
public final class MissingContent {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/MissingMappings");
    static final String KEY = "legacyconnector_names";

    /** One name that is gone; {@link #target} is the legacy block or item a mod named instead. */
    public static final class Missing {
        public final boolean block;
        public final String name;
        public final int id;
        public Object target;
        /** A mod dealt with it without a replacement (ignore, or only the item of a block is gone). */
        public boolean handled;

        public Missing(boolean block, String name, int id) {
            this.block = block;
            this.name = name;
            this.id = id;
        }
    }

    public interface Names {
        void add(boolean block, ResourceLocation modern, String legacyName, int meta);
    }

    /** What a legacy version's platform knows of its own content. */
    public interface Lane {
        void collect(Names out);

        /** Posts the version's event to its mods and writes the answers into {@code missing}. */
        void ask(List<Missing> missing);

        /** The modern id of a legacy block or item, or null. */
        ResourceLocation idOf(boolean block, Object target, int meta);
    }

    /** The open world's aliases by kind ("block", "item"). */
    private static final Map<String, Map<ResourceLocation, ResourceLocation>> ALIASES = new LinkedHashMap<>();
    /** The names to save; the registries do not change once a world opens. */
    private static CompoundTag names;

    private MissingContent() {}

    public static void onLevelRead(CompoundTag root) {
        try {
            if (!org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.active()) MissingMappings1201.clear();
            read(root.getCompound(KEY), lanes());
        } catch (Throwable t) {
            LOG.error("Reading the legacy names of the world failed; renamed content is not remapped", t);
        }
    }

    public static void onLevelWrite(CompoundTag root) {
        try {
            CompoundTag out = write(lanes());
            if (!out.isEmpty()) root.put(KEY, out);
        } catch (Throwable t) {
            LOG.error("Writing the legacy names of the world failed", t);
        }
    }

    public static void onServerStopped() {
        ALIASES.clear();
        MissingMappings1201.clear();
    }

    private static Map<String, Lane> lanes() {
        Map<String, Lane> out = new LinkedHashMap<>();
        for (LegacyPlatform p : LegacyMods.platforms()) {
            Lane lane = p.missingContent();
            if (lane != null) out.put(p.version(), lane);
        }
        return out;
    }

    static synchronized CompoundTag write(Map<String, Lane> lanes) {
        if (names == null) {
            names = new CompoundTag();
            lanes.forEach((version, lane) -> {
                CompoundTag kinds = new CompoundTag();
                lane.collect((block, modern, legacyName, meta) -> {
                    String kind = kind(block);
                    if (!kinds.contains(kind)) kinds.put(kind, new ListTag());
                    CompoundTag e = new CompoundTag();
                    e.putString("K", modern.toString());
                    if (!legacyName.equals(modern.toString())) e.putString("N", legacyName);
                    if (meta != 0) e.putInt("M", meta);
                    ((ListTag) kinds.get(kind)).add(e);
                });
                if (!kinds.isEmpty()) names.put(version, kinds);
            });
        }
        CompoundTag out = new CompoundTag();
        if (!names.isEmpty()) out.put("names", names); // only written to disk, never changed
        CompoundTag aliases = new CompoundTag();
        ALIASES.forEach((kind, map) -> {
            ListTag list = new ListTag();
            map.forEach((from, to) -> {
                CompoundTag e = new CompoundTag();
                e.putString("K", from.toString());
                e.putString("V", to.toString());
                list.add(e);
            });
            aliases.put(kind, list);
        });
        if (!aliases.isEmpty()) out.put("aliases", aliases);
        return out;
    }

    private record Saved(ResourceLocation modern, int meta) {}

    static void read(CompoundTag saved, Map<String, Lane> lanes) {
        ALIASES.clear();
        CompoundTag aliases = saved.getCompound("aliases");
        for (String kind : aliases.getAllKeys()) {
            ListTag list = aliases.getList(kind, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                ResourceLocation from = ResourceLocation.tryParse(list.getCompound(i).getString("K")), to = ResourceLocation.tryParse(list.getCompound(i).getString("V"));
                if (from != null && to != null) alias(kind.equals("block"), from, to);
            }
        }
        lanes.forEach((version, lane) -> {
            CompoundTag kinds = saved.getCompound("names").getCompound(version);
            List<Missing> missing = new ArrayList<>();
            Map<Missing, List<Saved>> gone = new LinkedHashMap<>();
            for (boolean block : new boolean[] {true, false}) {
                Registry<?> registry = registry(block);
                Map<String, Missing> byName = new LinkedHashMap<>();
                ListTag list = kinds.getList(kind(block), Tag.TAG_COMPOUND);
                java.util.Set<String> present = new java.util.HashSet<>(); // only a subtype is gone: the mod still has the item
                for (int i = 0; i < list.size(); i++) {
                    ResourceLocation key = ResourceLocation.tryParse(list.getCompound(i).getString("K"));
                    if (key != null && registry.containsKey(key)) present.add(nameOf(list.getCompound(i)));
                }
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag e = list.getCompound(i);
                    ResourceLocation key = ResourceLocation.tryParse(e.getString("K"));
                    if (key == null || registry.containsKey(registry.resolve(key))) continue;
                    String name = nameOf(e);
                    if (present.contains(name)) continue;
                    Missing m = byName.get(name);
                    if (m == null) {
                        byName.put(name, m = new Missing(block, name, i));
                        missing.add(m);
                    }
                    gone.computeIfAbsent(m, k -> new ArrayList<>()).add(new Saved(key, e.getInt("M")));
                }
            }
            if (missing.isEmpty()) return;
            lane.ask(missing);
            int remapped = 0;
            List<String> left = new ArrayList<>();
            for (Missing m : missing) {
                boolean done = false;
                if (m.target != null) {
                    for (Saved s : gone.get(m)) {
                        ResourceLocation to = lane.idOf(m.block, m.target, s.meta());
                        done |= to != null && alias(m.block, s.modern(), to);
                    }
                }
                if (done) remapped++;
                else if (!m.handled) left.add(m.name);
            }
            LOG.info("{} block and item name(s) of this world's {} mods are gone, {} remapped by their mods", missing.size(), version, remapped);
            if (!left.isEmpty()) LOG.warn("Missing from this world's {} mods (they load as nothing): {}", version, sample(left));
        });
    }

    private static String nameOf(CompoundTag saved) {
        return saved.contains("N") ? saved.getString("N") : saved.getString("K");
    }

    private static boolean alias(boolean block, ResourceLocation from, ResourceLocation to) {
        Registry<?> registry = registry(block);
        if (registry.containsKey(from) || !registry.containsKey(registry.resolve(to))) return false;
        if (!MissingMappings1201.alias(registry.key().location(), registry, from, to)) return false;
        ALIASES.computeIfAbsent(kind(block), k -> new LinkedHashMap<>()).put(from, to);
        return true;
    }

    private static Registry<?> registry(boolean block) {
        return block ? BuiltInRegistries.BLOCK : BuiltInRegistries.ITEM;
    }

    private static String kind(boolean block) {
        return block ? "block" : "item";
    }

    private static String sample(Collection<String> names) {
        return names.size() <= 12 ? names.toString() : names.stream().limit(12).toList() + " and " + (names.size() - 12) + " more";
    }

    /** For tests. */
    static synchronized void resetNames() {
        names = null;
    }
}
