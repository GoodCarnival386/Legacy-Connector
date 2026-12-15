package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * 1.20.1's {@code Advancement} became the data record {@code Advancement} plus the {@code AdvancementHolder} that pairs it with its id; the class rename maps
 * the old class to the holder, and what the old class answered itself is read from the record here.
 */
public final class AdvancementCompat {
    private AdvancementCompat() {}

    /**
     * 1.20.1's {@code new Advancement(id, parent, display, rewards, criteria, requirements, sendsTelemetry)}: the record with the
     * parent's id and the requirement lists, in the holder that gives it its id. Mods build client-side stand-ins this way (an advancement
     * query's answers made one for every reply, and each failed on the client thread).
     */
    public static AdvancementHolder newAdvancement(ResourceLocation id, @Nullable AdvancementHolder parent, @Nullable DisplayInfo display,
            @Nullable net.minecraft.advancements.AdvancementRewards rewards, @Nullable Map<String, Criterion<?>> criteria,
            @Nullable String[][] requirements, boolean sendsTelemetry) {
        java.util.List<java.util.List<String>> lists = new java.util.ArrayList<>();
        if (requirements != null) {
            for (String[] any : requirements) if (any != null) lists.add(java.util.List.of(any));
        }
        Advancement advancement = new Advancement(java.util.Optional.ofNullable(parent).map(AdvancementHolder::id),
                java.util.Optional.ofNullable(display), rewards == null ? net.minecraft.advancements.AdvancementRewards.EMPTY : rewards,
                criteria == null ? Map.of() : criteria, new net.minecraft.advancements.AdvancementRequirements(lists), sendsTelemetry);
        return new AdvancementHolder(id, advancement);
    }

    public static LegacyAdvancementList clientList(ClientAdvancements advancements) {
        return new LegacyAdvancementList(advancements.getTree());
    }

    public static AdvancementHolder nodeHolder(AdvancementNode node) {
        return node.holder();
    }

    @Nullable
    public static DisplayInfo getDisplay(AdvancementHolder holder) {
        return holder.value().display().orElse(null);
    }

    public static Map<String, Criterion<?>> getCriteria(AdvancementHolder holder) {
        return holder.value().criteria();
    }

    /** {@code Advancement.requirements} (field read, 1.20.1 and older: OR-groups of criterion names, all of which must hold): 1.21.1's lists as arrays. */
    public static String[][] getRequirements(AdvancementHolder holder) {
        java.util.List<java.util.List<String>> groups = holder.value().requirements().requirements();
        String[][] out = new String[groups.size()][];
        for (int i = 0; i < out.length; i++) out[i] = groups.get(i).toArray(new String[0]);
        return out;
    }

    public static Component getChatComponent(AdvancementHolder holder) {
        return Advancement.name(holder);
    }

    /** The parent advancement, looked up where the holder lives: the connected client's tree, else the server's advancement manager. */
    @Nullable
    public static AdvancementHolder getParent(AdvancementHolder holder) {
        ResourceLocation parent = holder.value().parent().orElse(null);
        if (parent == null) return null;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.getAdvancements().get(parent);
        return Client.get(parent);
    }

    /** The root of the tree this advancement is in (the node's root), or itself. */
    public static AdvancementHolder getRoot(AdvancementHolder holder) {
        AdvancementHolder at = holder;
        for (int guard = 0; guard < 64; guard++) {
            AdvancementHolder parent = getParent(at);
            if (parent == null) return at;
            at = parent;
        }
        return at;
    }

    /** Kept apart so the dedicated server never loads the client classes. */
    private static final class Client {
        @Nullable
        static AdvancementHolder get(ResourceLocation id) {
            var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
            if (connection == null) return null;
            AdvancementNode node = connection.getAdvancements().getTree().get(id);
            return node == null ? null : node.holder();
        }
    }
}
