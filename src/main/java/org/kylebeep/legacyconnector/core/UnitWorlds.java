package org.kylebeep.legacyconnector.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Worlds in which a namespace changed hands. Of two hosted versions of one mod the newer one has the mod's namespace and the older one its unit id
 * ({@code bloodmagic_l1122}); a mod that is there once has the mod's namespace, whatever its version. So when the second copy is added to a world,
 * {@code bloodmagic:altar} in what was saved before is the older copy's altar, and in what is saved from now on the newer one's. A name only one copy has
 * gets an alias ({@link MissingContent}); one that both have can only be told by when it was saved. A world of a build that gave both copies the plain
 * namespace has the newer copy's things under the names both have ({@link #MIXED}): there only a name the newer copy does not have is the older one's.
 *
 * <p>The world gets a file, {@code data/legacyconnector_units.dat}, with the owner of each such namespace in every era; a new era begins when an owner
 * changes. A chunk is saved with the number of its era ({@link #STAMP}; none: era 0, before there was a file) and its names are changed when it is read
 * ({@link #chunk}). Players, statistics, advancements and dimension folders are few: they are changed when the era begins, before a level is made.
 * A world without such a mod has no file, and nothing is added to it.</p>
 */
public final class UnitWorlds {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/UnitWorlds");
    static final String FILE = "legacyconnector_units.dat";
    /** In a saved chunk: the era it was saved in. */
    static final String STAMP = "legacyconnector_era";
    /** An owner that is no mod of the legacy versions with names in {@link MissingContent}: the 1.20.1 family or a mod of the game's own version. */
    static final String OTHER = "other";
    /** Before the version of an older copy that had plain names of the namespace at the same time: {@code other+1.12.2}. */
    static final String MIXED = OTHER + "+";
    private static final Pattern UNIT = Pattern.compile("(.+)_l\\d+");

    /** What kind of thing a name stands for. */
    enum What { BLOCK, ITEM, ENTITY, EFFECT, BLOCK_ENTITY, BIOME, ENCHANTMENT, POTION, FLUID, STAT, ADVANCEMENT }

    /** What there is now. */
    interface Entries {
        boolean has(What what, String name);

        /** Whether a name finds something, itself or by an alias; true when nobody can say. */
        default boolean taken(What what, String name) {
            return has(what, name);
        }
    }

    /**
     * Names of the namespaces that changed hands: {@code units} namespace to unit id, {@code only} the same where just the names nobody has now are the
     * older copy's.
     */
    record Rule(Map<String, String> units, Map<String, String> only, Entries entries) {
        /** The older copy's name now, or the name itself. */
        String of(What what, String name) {
            String moved = anyway(name);
            if (!moved.equals(name)) return entries.has(what, moved) ? moved : name;
            moved = to(only, name);
            return moved.equals(name) || !entries.has(what, moved) || entries.taken(what, name) ? name : moved;
        }

        /** The same for a name nobody can be asked about (a dimension: Dimensions1122 finds those of {@code only}). */
        String anyway(String name) {
            return to(units, name);
        }

        String advancement(String name) {
            String moved = anyway(name);
            return moved.equals(name) ? of(What.ADVANCEMENT, name) : moved;
        }

        private static String to(Map<String, String> units, String name) {
            int colon = name.indexOf(':');
            String unit = colon <= 0 ? null : units.get(name.substring(0, colon));
            return unit == null ? name : unit + name.substring(colon);
        }
    }

    /** What the open world knows; null without a namespace that has or had two copies. */
    private record State(Path file, List<Map<String, String>> eras, List<Rule> rules, int done, Rule level) {
        int era() {
            return eras.size() - 1;
        }
    }

    private static volatile State state;

    private UnitWorlds() {}

    // ------------------------------------------------------------------ who has a namespace

    /** The namespaces with an older copy beside the newer one now: namespace to version to unit id. */
    static Map<String, Map<String, String>> units() {
        Map<String, Map<String, String>> out = new HashMap<>();
        for (LegacyModRecord mod : LegacyMods.all()) {
            Matcher m = UNIT.matcher(mod.modernId);
            if (m.matches() && !ownerNow(m.group(1)).isEmpty()) out.computeIfAbsent(m.group(1), k -> new HashMap<>()).put(mod.version, mod.modernId);
        }
        return out;
    }

    /**
     * The unit ids of mods that have their own namespace now: unit id to namespace. When the newer copy leaves a world, the older one gets the plain names back;
     * most old names have an alias ({@link MissingContent}), not those of things the layer makes for a mod (spawn eggs, buckets). A unit id is nobody else's name.
     */
    private static Map<String, String> back() {
        Map<String, String> out = new HashMap<>();
        for (LegacyModRecord mod : LegacyMods.all()) if (!UNIT.matcher(mod.modernId).matches()) out.put(unit(mod.modernId, mod.version), mod.modernId);
        for (LegacyModRecord mod : LegacyMods.all()) out.remove(mod.modernId);
        return out;
    }

    static String unit(String namespace, String version) {
        return namespace + "_l" + version.replaceAll("[^a-z0-9]", "");
    }

    /** The version whose mod has the namespace now, {@link #OTHER}, or the empty string when nobody has. */
    private static String ownerNow(String namespace) {
        for (LegacyModRecord mod : LegacyMods.all()) if (mod.modernId.equals(namespace)) return mod.version;
        var mods = net.neoforged.fml.ModList.get();
        return mods != null && mods.isLoaded(namespace) ? OTHER : "";
    }

    /**
     * Whose the namespace was when {@code level.dat} was written: {@link MissingContent} saved the names of the legacy versions' content there and
     * {@code MissingMappings1201} the 1.20.1 family's. Where both have some (a build that registered both copies under one name) it is {@link #MIXED}.
     */
    static String ownerIn(CompoundTag root, String namespace) {
        String start = namespace + ":";
        CompoundTag registries = root.getCompound("fml").getCompound("Registries");
        boolean other = false;
        for (String registry : registries.getAllKeys()) other |= names(registries.getCompound(registry).getList("ids", Tag.TAG_COMPOUND), start);
        CompoundTag versions = root.getCompound(MissingContent.KEY).getCompound("names");
        String owner = "";
        List<String> oldestFirst = new ArrayList<>(versions.getAllKeys());
        oldestFirst.sort(java.util.Comparator.comparing(v -> v.startsWith("b") ? Runtime.Version.parse("1") : Runtime.Version.parse(v))); // as numbers: 1.7.10 is before 1.12.2
        for (String version : oldestFirst) {
            CompoundTag kinds = versions.getCompound(version);
            for (MissingContent.Kind kind : MissingContent.Kind.values()) if (names(kinds.getList(kind.key, Tag.TAG_COMPOUND), start)) owner = version; // the newest one
        }
        return !other ? owner : owner.isEmpty() ? OTHER : MIXED + owner;
    }

    /**
     * The {@code fml} part of {@code level.dat} (what {@code MissingMappings1201} asks the 1.20.1 mods about), without the names that were an older copy's in a
     * {@link #MIXED} world. The newer copy never had them, and it may answer for every missing name of its namespace: Forge's {@code getValue} of a name that
     * does not exist is air, so a mod that maps a name by a rule turned the older copy's things into air.
     */
    public static CompoundTag newerNames(CompoundTag root) {
        CompoundTag fml = root.getCompound("fml");
        if (!fml.contains("Registries", Tag.TAG_COMPOUND)) return fml;
        try {
            Map<String, String> mixed = new HashMap<>();
            units().forEach((namespace, units) -> {
                String owner = ownerIn(root, namespace);
                String unit = owner.startsWith(MIXED) ? units.get(owner.substring(MIXED.length())) : null;
                if (unit != null) mixed.put(namespace, unit);
            });
            return newerNames(root, mixed);
        } catch (RuntimeException | LinkageError e) {
            LOG.error("Cannot tell which names of this world were an older version's of a mod", e);
            return fml;
        }
    }

    /** {@code mixed}: namespace to the older copy's unit id. */
    static CompoundTag newerNames(CompoundTag root, Map<String, String> mixed) {
        Map<ResourceLocation, Set<String>> older = new HashMap<>();
        CompoundTag versions = root.getCompound(MissingContent.KEY).getCompound("names");
        for (String version : versions.getAllKeys()) {
            for (MissingContent.Kind kind : MissingContent.Kind.values()) {
                ListTag list = versions.getCompound(version).getList(kind.key, Tag.TAG_COMPOUND);
                for (int i = 0; i < list.size(); i++) older.computeIfAbsent(kind.registry().key().location(), k -> new HashSet<>()).add(list.getCompound(i).getString("K"));
            }
        }
        CompoundTag fml = root.getCompound("fml");
        if (older.isEmpty() && mixed.isEmpty()) return fml;
        fml = fml.copy();
        CompoundTag registries = fml.getCompound("Registries");
        for (String name : registries.getAllKeys()) {
            ResourceLocation key = ResourceLocation.tryParse(name);
            Registry<?> registry = key == null ? null : BuiltInRegistries.REGISTRY.get(key);
            if (registry == null) continue;
            Set<String> listed = older.getOrDefault(key, Set.of());
            // what the layer itself made for the older copy (spawn eggs, buckets, fluids) is on no list
            registries.getCompound(name).getList("ids", Tag.TAG_COMPOUND).removeIf(t -> {
                ResourceLocation id = ResourceLocation.tryParse(((CompoundTag) t).getString("K"));
                if (id == null || registry.containsKey(id)) return false;
                String unit = mixed.get(id.getNamespace());
                return listed.contains(id.toString()) || unit != null && registry.containsKey(ResourceLocation.fromNamespaceAndPath(unit, id.getPath()));
            });
        }
        return fml;
    }

    private static boolean names(ListTag list, String start) {
        for (int i = 0; i < list.size(); i++) if (list.getCompound(i).getString("K").startsWith(start)) return true;
        return false;
    }

    // ------------------------------------------------------------------ the world's file

    /** {@code level.dat} was read ({@code world}: the world's folder). */
    public static void onLevelRead(CompoundTag root, Path world) {
        state = null;
        try {
            Map<String, Map<String, String>> units = units();
            Path file = world.resolve("data").resolve(FILE);
            if (units.isEmpty() && !Files.exists(file)) return;
            CompoundTag saved = Files.exists(file) ? NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()) : new CompoundTag();
            List<Map<String, String>> eras = eras(saved, units.keySet(), namespace -> ownerIn(root, namespace), UnitWorlds::ownerNow);
            List<Rule> rules = new ArrayList<>();
            Entries entries = entries();
            Map<String, String> back = back();
            for (Map<String, String> era : eras) rules.add(rule(era, units, back, entries));
            state = new State(file, eras, rules, saved.getInt("Done"), rule(erasOf(root, units), units, back, entries));
        } catch (IOException | RuntimeException | LinkageError e) {
            LOG.error("Cannot tell which of a mod's two versions the names in this world belong to; names both have are read as the newer version's", e);
        }
    }

    /** The eras of a world with the one that is open now: {@code before} and {@code now} name the owner of a namespace in the world as it was and today. */
    static List<Map<String, String>> eras(CompoundTag saved, Set<String> units, java.util.function.UnaryOperator<String> before, java.util.function.UnaryOperator<String> now) {
        List<Map<String, String>> eras = new ArrayList<>();
        ListTag list = saved.getList("Eras", Tag.TAG_COMPOUND);
        Set<String> tracked = new TreeSet<>(units);
        for (int i = 0; i < list.size(); i++) {
            Map<String, String> era = new TreeMap<>();
            for (String namespace : list.getCompound(i).getAllKeys()) era.put(namespace, list.getCompound(i).getString(namespace));
            tracked.addAll(era.keySet());
            eras.add(era);
        }
        if (eras.isEmpty()) eras.add(new TreeMap<>());
        Map<String, String> today = new TreeMap<>();
        for (String namespace : tracked) {
            today.put(namespace, now.apply(namespace));
            if (eras.stream().allMatch(e -> e.containsKey(namespace))) continue;
            String owner = before.apply(namespace);
            eras.forEach(e -> e.putIfAbsent(namespace, owner));
        }
        if (list.isEmpty() || !today.equals(eras.get(eras.size() - 1))) eras.add(today);
        return eras;
    }

    /** Whose the namespaces were when {@code level.dat} was written. */
    private static Map<String, String> erasOf(CompoundTag root, Map<String, Map<String, String>> units) {
        Map<String, String> era = new HashMap<>();
        for (String namespace : units.keySet()) era.put(namespace, ownerIn(root, namespace));
        return era;
    }

    /** What changes in something saved in {@code era}; null for nothing. {@code back}: {@link #back()}. */
    static Rule rule(Map<String, String> era, Map<String, Map<String, String>> units, Map<String, String> back, Entries entries) {
        Map<String, String> moved = new HashMap<>(back), only = new HashMap<>();
        era.forEach((namespace, owner) -> {
            boolean mixed = owner.startsWith(MIXED);
            String unit = units.getOrDefault(namespace, Map.of()).get(mixed ? owner.substring(MIXED.length()) : owner);
            if (unit != null) (mixed ? only : moved).put(namespace, unit);
        });
        return moved.isEmpty() && only.isEmpty() ? null : new Rule(moved, only, entries);
    }

    /** The entries of the game now. The registries that come with a world are asked while a server has them. */
    private static Entries entries() {
        Map<String, Map<String, String>> units = units();
        return new Entries() {
            @Override
            public boolean has(What what, String name) {
                ResourceLocation id = ResourceLocation.tryParse(name);
                if (id == null) return false;
                if (what == What.ADVANCEMENT) return advancement(id);
                Registry<?> registry = registry(what);
                return registry != null && registry.containsKey(id);
            }

            @Override
            public boolean taken(What what, String name) {
                ResourceLocation id = ResourceLocation.tryParse(name);
                if (id == null) return true;
                if (what == What.ADVANCEMENT) return advancement(id);
                Registry<?> registry = registry(what);
                if (registry == null) return true;
                ResourceLocation found = registry.resolve(id);
                return registry.containsKey(found) && !PlainNames.leads(id, found, units);
            }
        };
    }

    private static boolean advancement(ResourceLocation id) {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server != null && server.getAdvancements().get(id) != null;
    }

    /** Null for one that comes with a world, without a server. */
    private static Registry<?> registry(What what) {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return switch (what) {
            case BLOCK -> BuiltInRegistries.BLOCK;
            case ITEM -> BuiltInRegistries.ITEM;
            case ENTITY -> BuiltInRegistries.ENTITY_TYPE;
            case EFFECT -> BuiltInRegistries.MOB_EFFECT;
            case BLOCK_ENTITY -> BuiltInRegistries.BLOCK_ENTITY_TYPE;
            case POTION -> BuiltInRegistries.POTION;
            case FLUID -> BuiltInRegistries.FLUID;
            case STAT -> BuiltInRegistries.CUSTOM_STAT;
            case BIOME -> server == null ? null : server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
            case ENCHANTMENT -> server == null ? null : server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
            case ADVANCEMENT -> null;
        };
    }

    /** Before the first level is made: what is changed at once, and the file. */
    public static void onServerStarting() {
        State now = state;
        if (now == null) return;
        // the single player: read before there were enchantments (level)
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        CompoundTag single = server == null ? null : server.getWorldData().getLoadedPlayerTag();
        if (single != null && now.level != null) player(single, now.level);
        if (now.done < now.era()) {
            Path world = now.file.getParent().getParent();
            Rule rule = now.rules.get(now.era() - 1);
            try {
                if (rule != null) {
                    int changed = players(world, rule);
                    LOG.info("The versions of a mod in this world changed; {} player file(s) got the names their things have now, chunks follow when they are read", changed);
                }
                dimensions(world, now.eras.get(now.era() - 1), now.eras.get(now.era()), units());
            } catch (RuntimeException e) {
                LOG.error("The players' files of this world could not all be changed", e);
            }
        }
        try {
            CompoundTag out = new CompoundTag();
            ListTag eras = new ListTag();
            for (Map<String, String> era : now.eras) {
                CompoundTag e = new CompoundTag();
                era.forEach(e::putString);
                eras.add(e);
            }
            out.put("Eras", eras);
            out.putInt("Done", now.era());
            Files.createDirectories(now.file.getParent());
            write(now.file, out);
        } catch (IOException e) {
            LOG.error("Cannot write {}", now.file, e);
        }
    }

    public static void onServerStopped() {
        state = null;
    }

    private static void write(Path file, CompoundTag tag) throws IOException {
        Path part = file.resolveSibling(file.getFileName() + ".part");
        NbtIo.writeCompressed(tag, part);
        Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
    }

    // ------------------------------------------------------------------ chunks

    /** A chunk, or the entities of one, is about to be written. */
    public static void stamp(CompoundTag chunk) {
        State now = state;
        if (now != null && chunk != null) chunk.putInt(STAMP, now.era());
    }

    /** A chunk, or the entities of one, was read. */
    public static CompoundTag chunk(CompoundTag chunk) {
        State now = state;
        if (now == null || chunk == null) return chunk;
        int era = Math.max(0, chunk.getInt(STAMP));
        Rule rule = era < now.rules.size() ? now.rules.get(era) : null;
        if (rule != null) {
            try {
                chunk(chunk, rule);
            } catch (RuntimeException e) {
                LOG.error("The names in a chunk could not be changed", e);
            }
        }
        return chunk;
    }

    static void chunk(CompoundTag chunk, Rule rule) {
        ListTag sections = chunk.getList("sections", Tag.TAG_COMPOUND);
        for (int i = 0; i < sections.size(); i++) {
            ListTag palette = sections.getCompound(i).getCompound("block_states").getList("palette", Tag.TAG_COMPOUND);
            for (int j = 0; j < palette.size(); j++) rename(palette.getCompound(j), "Name", What.BLOCK, rule);
            ListTag biomes = sections.getCompound(i).getCompound("biomes").getList("palette", Tag.TAG_STRING);
            for (int j = 0; j < biomes.size(); j++) biomes.set(j, StringTag.valueOf(rule.of(What.BIOME, biomes.getString(j))));
        }
        ticks(chunk.getList("block_ticks", Tag.TAG_COMPOUND), What.BLOCK, rule);
        ticks(chunk.getList("fluid_ticks", Tag.TAG_COMPOUND), What.FLUID, rule);
        for (String key : List.of("block_entities", "entities", "Entities")) if (chunk.get(key) != null) walk(key, chunk.get(key), rule);
    }

    private static void ticks(ListTag ticks, What what, Rule rule) {
        for (int i = 0; i < ticks.size(); i++) rename(ticks.getCompound(i), "i", what, rule);
    }

    private static void rename(CompoundTag tag, String key, What what, Rule rule) {
        if (!tag.contains(key, Tag.TAG_STRING)) return;
        String name = tag.getString(key), now = rule.of(what, name);
        if (!now.equals(name)) tag.putString(key, now);
    }

    /**
     * The names of the game's own save format, known by the shape of what they are in. The old mods' data (a hosted tile's {@code legacy}, a stack's
     * {@code custom_data}) keeps its names: they are the mods' own, which did not change.
     */
    static void walk(String key, Tag tag, Rule rule) {
        if (tag instanceof ListTag list) {
            for (Tag t : list) walk(key, t, rule);
            return;
        }
        if (!(tag instanceof CompoundTag c)) return;
        if (c.contains("id", Tag.TAG_STRING)) {
            What what = switch (key) {
                case "entities", "Entities", "Passengers", "Entity", "entity", "entity_data", "minecraft:entity_data", "minecraft:bucket_entity_data" -> What.ENTITY;
                case "block_entities", "block_entity_data", "minecraft:block_entity_data" -> What.BLOCK_ENTITY;
                default -> c.contains("count", Tag.TAG_ANY_NUMERIC) || c.contains("components", Tag.TAG_COMPOUND) ? What.ITEM
                        : c.contains("amplifier") || c.contains("duration") ? What.EFFECT : null;
            };
            if (what != null) rename(c, "id", what, rule);
        }
        if (c.contains("Name", Tag.TAG_STRING) && key.toLowerCase(java.util.Locale.ROOT).endsWith("state")) rename(c, "Name", What.BLOCK, rule);
        if (key.equals("minecraft:potion_contents")) rename(c, "potion", What.POTION, rule);
        if ((key.equals("minecraft:enchantments") || key.equals("minecraft:stored_enchantments")) && c.contains("levels", Tag.TAG_COMPOUND)) {
            CompoundTag levels = c.getCompound("levels");
            for (String name : List.copyOf(levels.getAllKeys())) {
                String now = rule.of(What.ENCHANTMENT, name);
                if (now.equals(name)) continue;
                levels.put(now, levels.get(name));
                levels.remove(name);
            }
        }
        for (String name : c.getAllKeys()) if (!name.equals("legacy") && !name.equals("custom_data") && !name.equals("minecraft:custom_data")) walk(name, c.get(name), rule);
    }

    // ------------------------------------------------------------------ players

    /** The single player in {@code level.dat} ({@code level}: that file's content), as long as the file is from before the second copy came. */
    public static CompoundTag level(CompoundTag root) {
        try {
            CompoundTag data = root.getCompound("Data");
            if (!data.contains("Player", Tag.TAG_COMPOUND)) return root;
            Map<String, Map<String, String>> units = units();
            Map<String, String> back = back();
            if (units.isEmpty() && back.isEmpty()) return root;
            Rule rule = rule(erasOf(root, units), units, back, entries());
            if (rule != null) player(data.getCompound("Player"), rule);
        } catch (RuntimeException | LinkageError e) {
            LOG.error("The names in level.dat's player could not be changed", e);
        }
        return root;
    }

    static void player(CompoundTag player, Rule rule) {
        for (String key : List.of("Dimension", "SpawnDimension")) if (player.contains(key, Tag.TAG_STRING)) player.putString(key, rule.anyway(player.getString(key)));
        CompoundTag death = player.getCompound("LastDeathLocation");
        if (death.contains("dimension", Tag.TAG_STRING)) death.putString("dimension", rule.anyway(death.getString("dimension")));
        walk("", player, rule);
    }

    private static int players(Path world, Rule rule) {
        int changed = 0;
        for (Path file : files(world.resolve("playerdata"), ".dat")) {
            try {
                CompoundTag player = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()), before = player.copy();
                player(player, rule);
                if (player.equals(before)) continue;
                write(file, player);
                changed++;
            } catch (IOException | RuntimeException e) {
                LOG.error("The names in {} could not be changed", file, e);
            }
        }
        for (Path file : files(world.resolve("stats"), ".json")) json(file, json -> stats(json, rule));
        for (Path file : files(world.resolve("advancements"), ".json")) json(file, json -> rekey(json, rule::advancement));
        return changed;
    }

    private static List<Path> files(Path folder, String end) {
        if (!Files.isDirectory(folder)) return List.of();
        try (var files = Files.list(folder)) {
            return files.filter(f -> f.getFileName().toString().endsWith(end)).toList();
        } catch (IOException e) {
            LOG.error("Cannot list {}", folder, e);
            return List.of();
        }
    }

    private static void json(Path file, java.util.function.Consumer<JsonObject> change) {
        try {
            JsonElement json = JsonParser.parseString(Files.readString(file));
            if (!json.isJsonObject()) return;
            String before = json.toString();
            change.accept(json.getAsJsonObject());
            if (json.toString().equals(before)) return;
            Path part = file.resolveSibling(file.getFileName() + ".part");
            Files.write(part, json.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            LOG.error("The names in {} could not be changed", file, e);
        }
    }

    static void stats(JsonObject json, Rule rule) {
        if (!json.has("stats") || !json.get("stats").isJsonObject()) return;
        for (var kind : json.getAsJsonObject("stats").entrySet()) {
            if (!kind.getValue().isJsonObject()) continue;
            What what = switch (kind.getKey()) {
                case "minecraft:mined" -> What.BLOCK;
                case "minecraft:killed", "minecraft:killed_by" -> What.ENTITY;
                case "minecraft:custom" -> What.STAT;
                default -> What.ITEM;
            };
            rekey(kind.getValue().getAsJsonObject(), name -> rule.of(what, name));
        }
    }

    private static void rekey(JsonObject json, java.util.function.UnaryOperator<String> names) {
        for (String name : List.copyOf(json.keySet())) {
            String now = names.apply(name);
            if (!now.equals(name)) json.add(now, json.remove(name));
        }
    }

    // ------------------------------------------------------------------ dimensions

    /** The folder {@code dimensions/<namespace>} goes with its owner, when no other is in the way. */
    private static void dimensions(Path world, Map<String, String> before, Map<String, String> now, Map<String, Map<String, String>> units) {
        Path dimensions = world.resolve("dimensions");
        if (!Files.isDirectory(dimensions)) return;
        Set<String> all = new HashSet<>(now.keySet());
        for (String namespace : all) {
            String was = before.getOrDefault(namespace, ""), is = now.get(namespace);
            String unit = units.getOrDefault(namespace, Map.of()).get(was);
            if (unit != null) move(dimensions.resolve(namespace), dimensions.resolve(unit)); // it got a unit id
            else if (!is.isEmpty() && !is.equals(OTHER) && !is.equals(was)) { // the other copy is gone, it has the mod's namespace again
                move(dimensions.resolve(unit(namespace, is)), dimensions.resolve(namespace));
            }
        }
    }

    private static void move(Path from, Path to) {
        if (!Files.isDirectory(from)) return;
        if (Files.exists(to)) {
            LOG.warn("{} is not used: {} is there already", from, to);
            return;
        }
        try {
            Files.move(from, to);
            LOG.info("The dimensions in {} are in {} now", from, to.getFileName());
        } catch (IOException e) {
            LOG.error("Cannot move {} to {}", from, to, e);
        }
    }
}
