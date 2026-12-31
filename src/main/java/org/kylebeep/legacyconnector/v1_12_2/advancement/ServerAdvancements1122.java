package org.kylebeep.legacyconnector.v1_12_2.advancement;

import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import legacyconnector.v1_12_2.net.minecraft.advancements.Advancement;
import legacyconnector.v1_12_2.net.minecraft.advancements.AdvancementManager;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.WorldServer;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.advancements.TreeNodePosition;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementManager;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.12.2's static advancement list over the advancements of the running server. Mods reach the list by reflection and add to it, take out of it, or empty
 * it and load everything again; each of these changes the game's own tree in place, and the by-id map beside it, so commands, triggers and the players'
 * tabs (at their next reload, as in 1.12.2) follow. What the data packs gave is remembered before the first change: it is what
 * {@code AdvancementManager.reload} reads again.
 */
public final class ServerAdvancements1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Advancements1122");
    /** What each manager of the game had loaded before the first change. */
    private static final Map<ServerAdvancementManager, Map<net.minecraft.resources.ResourceLocation, AdvancementHolder>> LOADED =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static boolean listening;

    private ServerAdvancements1122() {}

    private static ServerAdvancementManager manager() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.getAdvancements();
    }

    /** The running server's tree; an empty one that nothing keeps without a server. */
    public static AdvancementTree tree() {
        var manager = manager();
        return manager == null ? new AdvancementTree() : manager.tree();
    }

    private static Map<net.minecraft.resources.ResourceLocation, AdvancementHolder> loaded(ServerAdvancementManager manager) {
        listen();
        return LOADED.computeIfAbsent(manager, m -> new LinkedHashMap<>(m.advancements));
    }

    /** The by-id map holds what the tree holds. */
    private static void follow(ServerAdvancementManager manager) {
        Map<net.minecraft.resources.ResourceLocation, AdvancementHolder> now = new LinkedHashMap<>();
        for (AdvancementNode node : manager.tree().nodes()) now.put(node.holder().id(), node.holder());
        manager.advancements = Collections.unmodifiableMap(now);
    }

    public static void clear() {
        var manager = manager();
        if (manager == null) return;
        loaded(manager);
        manager.tree().clear();
        follow(manager);
    }

    /** Takes them out with everything below them. */
    public static void remove(Set<net.minecraft.resources.ResourceLocation> ids) {
        var manager = manager();
        if (manager == null) return;
        loaded(manager);
        manager.tree().remove(ids);
        follow(manager);
    }

    /** Adds the ones whose parents are there or come with them, and takes these out of the map, as 1.12.2 did. */
    public static void add(Map<ResourceLocation, Advancement.Builder> builders) {
        var manager = manager();
        if (manager == null) return;
        loaded(manager);
        List<AdvancementHolder> holders = new ArrayList<>();
        for (var e : builders.entrySet()) {
            if (e.getKey() == null || e.getValue() == null) continue;
            AdvancementHolder holder = holder(e.getKey(), e.getValue());
            if (holder != null) holders.add(holder);
        }
        manager.tree().addAll(holders);
        follow(manager);
        Set<net.minecraft.resources.ResourceLocation> in = new HashSet<>();
        for (AdvancementHolder holder : holders) if (manager.tree().get(holder.id()) != null) in.add(holder.id());
        builders.keySet().removeIf(id -> id != null && in.contains(id.mcc$modern()));
    }

    /** The advancement a builder makes for the game, or null when it cannot be one (logged). */
    private static AdvancementHolder holder(ResourceLocation id, Advancement.Builder builder) {
        var name = id.mcc$modern();
        AdvancementHolder same = builder.mcc$holder();
        if (same != null) return same.id().equals(name) ? same : new AdvancementHolder(name, same.value());
        var json = builder.mcc$file() != null ? builder.mcc$file() : BuiltAdvancements1122.toModern(name.toString(), builder);
        if (json == null) return null;
        var ops = ServerLifecycleHooks.getCurrentServer().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var read = net.minecraft.advancements.Advancement.CODEC.parse(ops, json);
        if (read.error().isPresent()) LOG.error("Parsing error loading the advancement {} of a 1.12.2 mod: {}", name, read.error().get().message());
        return read.result().map(a -> new AdvancementHolder(name, a)).orElse(null);
    }

    /** Puts a builder of each advancement the data packs gave into the map, for the namespaces asked for and the names not in it yet. */
    public static void read(Map<ResourceLocation, Advancement.Builder> into, Predicate<String> namespaces) {
        var manager = manager();
        if (manager == null) return;
        for (AdvancementHolder holder : loaded(manager).values()) {
            if (!namespaces.test(holder.id().getNamespace())) continue;
            Advancement advancement = Advancement.mcc$of(holder);
            if (!into.containsKey(advancement.getId())) into.put(advancement.getId(), advancement.copy());
        }
    }

    /** Whether a mod's jar may have brought advancements of this namespace. */
    public static boolean ofMod(String namespace) {
        var mods = net.neoforged.fml.ModList.get();
        return !namespace.equals("minecraft") && mods != null && mods.isLoaded(namespace);
    }

    /** Places every tab, the last step of a reload. */
    public static void layout() {
        for (AdvancementNode root : tree().roots()) if (root.holder().value().display().isPresent()) TreeNodePosition.run(root);
    }

    private static synchronized void listen() {
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> {
            if (e.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) reloaded(ServerLifecycleHooks.getCurrentServer());
        });
    }

    /**
     * The game has loaded its data packs again, and its players are about to be given the new advancements: 1.12.2's reload asked the server's manager,
     * which may be a mod's.
     */
    public static void reloaded(MinecraftServer server) {
        if (server == null || server.overworld() == null || !(WorldBridge1122.wrap(server.overworld()) instanceof WorldServer world)) return;
        AdvancementManager manager = world.getAdvancementManager();
        if (manager == null || manager == AdvancementManager.INSTANCE) return;
        try {
            manager.reload();
        } catch (RuntimeException | LinkageError e) {
            LOG.error("The advancement manager {} of a 1.12.2 mod failed to reload", manager.getClass().getName(), e);
        }
    }
}
