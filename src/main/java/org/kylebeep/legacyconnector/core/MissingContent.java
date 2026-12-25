package org.kylebeep.legacyconnector.core;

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
import org.kylebeep.legacyconnector.compat.backport.BackportWorlds;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MissingMappings1201;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Blocks, items, entities and potion effects a world was saved with that its legacy mods (1.7.10 to 1.12.2) do not register any more. FML kept the names in {@code level.dat} and asked
 * the mods when the world was opened ({@code FMLMissingMappingsEvent}, 1.12 {@code RegistryEvent.MissingMappings}); what was renamed stayed in the world
 * (entities and effects: 1.12 only, the older event knew blocks and items).
 *
 * <p>Here {@code level.dat} gets the modern id, the mod's own name and the subtype of every one of a legacy mod. On opening a world the names
 * that are gone are handed to the platform of their version ({@link Lane#ask}), once per legacy name as in FML, and what the mods answer becomes a registry
 * alias of every subtype (see {@link MissingMappings1201}, which does the same for the in-place versions). The aliases are saved and leave with the world.</p>
 *
 * <p>A name no mod answers for is one the player is asked about before the world opens ({@link WorldQuestion}); one that a mod still has under another
 * modern id (the layer named it differently in an earlier version) gets an alias instead.</p>
 */
public final class MissingContent {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/MissingMappings");
    static final String KEY = "legacyconnector_names";

    /** What has names in a world; the save's name of the kind is the lower case one. */
    public enum Kind {
        BLOCK(BuiltInRegistries.BLOCK), ITEM(BuiltInRegistries.ITEM), ENTITY(BuiltInRegistries.ENTITY_TYPE), EFFECT(BuiltInRegistries.MOB_EFFECT);

        final Registry<?> registry;
        final String key = name().toLowerCase(java.util.Locale.ROOT);

        Kind(Registry<?> registry) {
            this.registry = registry;
        }

        public Registry<?> registry() {
            return registry;
        }
    }

    /** One name that is gone; {@link #target} is what a mod named instead (its version's block, item, entity entry or potion). */
    public static final class Missing {
        public final Kind kind;
        public final String name;
        public final int id;
        public Object target;
        /** A mod dealt with it without a replacement (ignore, warn, or only the item of a block is gone). */
        public boolean handled;
        /** A mod does not want the world opened without it. */
        public boolean refused;

        public Missing(Kind kind, String name, int id) {
            this.kind = kind;
            this.name = name;
            this.id = id;
        }
    }

    public interface Names {
        void add(Kind kind, ResourceLocation modern, String legacyName, int meta);
    }

    /** What a legacy version's platform knows of its own content. */
    public interface Lane {
        void collect(Names out);

        /** Posts the version's event to its mods and writes the answers into {@code missing}. */
        void ask(List<Missing> missing);

        /** The modern id of the target a mod named, or null. */
        ResourceLocation idOf(Kind kind, Object target, int meta);
    }

    /** The open world's aliases. */
    private static final Map<Kind, Map<ResourceLocation, ResourceLocation>> ALIASES = new LinkedHashMap<>();
    /** The names to save; the registries do not change once a world opens. */
    private static CompoundTag names;

    private MissingContent() {}

    public static void onLevelRead(CompoundTag root) {
        try {
            if (!org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime.active()) MissingMappings1201.clear();
            BackportWorlds.opened(root.getCompound(KEY));
            read(root.getCompound(KEY), lanes());
        } catch (Throwable t) {
            LOG.error("Reading the legacy names of the world failed; renamed content is not remapped", t);
        }
    }

    public static void onLevelWrite(CompoundTag root) {
        try {
            CompoundTag out = write(lanes());
            BackportWorlds.saved(out);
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
                lane.collect((kind, modern, legacyName, meta) -> {
                    if (!kinds.contains(kind.key)) kinds.put(kind.key, new ListTag());
                    CompoundTag e = new CompoundTag();
                    e.putString("K", modern.toString());
                    if (!legacyName.equals(modern.toString())) e.putString("N", legacyName);
                    if (meta != 0) e.putInt("M", meta);
                    ((ListTag) kinds.get(kind.key)).add(e);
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
            aliases.put(kind.key, list);
        });
        if (!aliases.isEmpty()) out.put("aliases", aliases);
        return out;
    }

    private record Saved(ResourceLocation modern, int meta) {}

    static void read(CompoundTag saved, Map<String, Lane> lanes) {
        ALIASES.clear();
        CompoundTag aliases = saved.getCompound("aliases");
        for (Kind kind : Kind.values()) {
            ListTag list = aliases.getList(kind.key, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                ResourceLocation from = ResourceLocation.tryParse(list.getCompound(i).getString("K")), to = ResourceLocation.tryParse(list.getCompound(i).getString("V"));
                if (from != null && to != null) alias(kind, from, to);
            }
        }
        // a version none of whose mods is left has names here all the same
        java.util.Set<String> versions = new java.util.LinkedHashSet<>(lanes.keySet());
        versions.addAll(saved.getCompound("names").getAllKeys());
        versions.forEach(version -> {
            Lane lane = lanes.get(version);
            CompoundTag kinds = saved.getCompound("names").getCompound(version);
            Map<Kind, Map<String, Map<Integer, ResourceLocation>>> current = new java.util.EnumMap<>(Kind.class);
            int renamed = 0;
            List<Missing> missing = new ArrayList<>();
            Map<Missing, List<Saved>> gone = new LinkedHashMap<>();
            for (Kind kind : Kind.values()) {
                Registry<?> registry = kind.registry;
                Map<String, Missing> byName = new LinkedHashMap<>();
                ListTag list = kinds.getList(kind.key, Tag.TAG_COMPOUND);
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
                    if (current.isEmpty()) collect(lane, current);
                    Map<Integer, ResourceLocation> now = current.get(kind).get(name);
                    if (now != null) {
                        ResourceLocation to = now.get(e.getInt("M"));
                        if (to != null && alias(kind, key, to)) renamed++;
                        continue;
                    }
                    if (present.contains(name)) continue;
                    Missing m = byName.get(name);
                    if (m == null) {
                        byName.put(name, m = new Missing(kind, name, i));
                        missing.add(m);
                    }
                    gone.computeIfAbsent(m, k -> new ArrayList<>()).add(new Saved(key, e.getInt("M")));
                }
            }
            int copies = version.equals("1.7.10") ? takeBackports(missing, gone) : 0;
            if (copies > 0) LOG.info("{} name(s) of this world are the game's own blocks and items now (mods.disableBackportCopies)", copies);
            if (renamed > 0) LOG.info("{} saved id(s) of this world's {} mods have another name now", renamed, version);
            if (missing.isEmpty()) return;
            if (lane != null) lane.ask(missing);
            int remapped = 0;
            List<String> left = new ArrayList<>();
            for (Missing m : missing) {
                boolean done = false;
                if (m.target != null) {
                    for (Saved s : gone.get(m)) {
                        ResourceLocation to = lane.idOf(m.kind, m.target, s.meta());
                        done |= to != null && alias(m.kind, s.modern(), to);
                    }
                }
                if (done) remapped++;
                else if (m.refused) WorldQuestion.refused(m.kind, m.name);
                else if (!m.handled) {
                    left.add(m.name);
                    WorldQuestion.gone(m.kind, m.name);
                }
            }
            LOG.info("{} name(s) of this world's {} mods are gone, {} remapped by their mods", missing.size(), version, remapped);
            if (!left.isEmpty()) LOG.warn("Missing from this world's {} mods (they load as nothing): {}", version, sample(left));
        });
    }

    /** What the version's mods have now: the modern id of every subtype, by legacy name. */
    private static void collect(Lane lane, Map<Kind, Map<String, Map<Integer, ResourceLocation>>> into) {
        for (Kind kind : Kind.values()) into.put(kind, new java.util.HashMap<>());
        if (lane == null) return;
        lane.collect((kind, modern, name, meta) -> {
            if (kind.registry.containsKey(modern)) into.get(kind).computeIfAbsent(name, k -> new java.util.HashMap<>()).putIfAbsent(meta, modern);
        });
    }

    /** Copies of the game's content that are switched off now: aliases to the game's, without asking the mods. */
    private static int takeBackports(List<Missing> missing, Map<Missing, List<Saved>> gone) {
        int before = missing.size();
        missing.removeIf(m -> {
            if (m.kind != Kind.BLOCK && m.kind != Kind.ITEM) return false;
            boolean done = false;
            for (Saved s : gone.get(m)) {
                ResourceLocation to = BackportWorlds.idOf(m.kind == Kind.BLOCK, m.name, s.meta());
                done |= to != null && alias(m.kind, s.modern(), to);
            }
            return done;
        });
        return before - missing.size();
    }

    private static String nameOf(CompoundTag saved) {
        return saved.contains("N") ? saved.getString("N") : saved.getString("K");
    }

    private static boolean alias(Kind kind, ResourceLocation from, ResourceLocation to) {
        Registry<?> registry = kind.registry;
        if (registry.containsKey(from) || !registry.containsKey(registry.resolve(to))) return false;
        if (!MissingMappings1201.alias(registry.key().location(), registry, from, to)) return false;
        ALIASES.computeIfAbsent(kind, k -> new LinkedHashMap<>()).put(from, to);
        return true;
    }

    private static String sample(Collection<String> names) {
        return names.size() <= 12 ? names.toString() : names.stream().limit(12).toList() + " and " + (names.size() - 12) + " more";
    }

    /** For tests. */
    static synchronized void resetNames() {
        names = null;
    }
}
