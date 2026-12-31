package legacyconnector.v1_12_2.net.minecraft.advancements;

import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_12_2.advancement.ServerAdvancements1122;

/**
 * A tree of advancements: the running server's ({@link AdvancementManager}), or on the client a view of the game's client advancement tree ({@code connection.getAdvancementManager()}).
 * (Created by area R2b for the client advancement manager.)
 */
public class AdvancementList {
    /** The tree itself, or null for the list of the running server, whose tree is another after each load of the data packs. */
    private final net.minecraft.advancements.AdvancementTree tree;

    public AdvancementList() {
        this(new net.minecraft.advancements.AdvancementTree());
    }

    /** The one list behind 1.12's advancement managers: what is done to it is done to the running server's advancements. */
    static AdvancementList mcc$ofServer() {
        return new AdvancementList(null);
    }

    public AdvancementList(net.minecraft.advancements.AdvancementTree tree) {
        this.tree = tree;
    }

    public net.minecraft.advancements.AdvancementTree mcc$modern() {
        return tree != null ? tree : ServerAdvancements1122.tree();
    }

    /** The roots as 1.12 handed them out: the tree's own set, so a mod can empty it and add them back in its own order (the tab order). */
    public Iterable<Advancement> getRoots() {
        return new Roots(mcc$modern());
    }

    public Iterable<Advancement> getAdvancements() {
        List<Advancement> out = new ArrayList<>();
        for (var node : mcc$modern().nodes()) out.add(Advancement.mcc$of(node.holder()));
        return out;
    }

    public Advancement getAdvancement(ResourceLocation id) {
        var node = id == null ? null : mcc$modern().get(id.mcc$modern());
        return node == null ? null : Advancement.mcc$of(node.holder());
    }

    /** Adds what the builders make, parents first whatever the order; the loaded ones leave the map, one whose parent is unknown stays in it. */
    public void loadAdvancements(java.util.Map<ResourceLocation, Advancement.Builder> builders) {
        if (tree == null) {
            ServerAdvancements1122.add(builders);
            return;
        }
        // the client's list, or one a mod made: the criteria stay on the server
        List<net.minecraft.advancements.AdvancementHolder> made = new ArrayList<>();
        builders.forEach((id, builder) -> made.add(builder.mcc$modern(id)));
        tree.addAll(made);
        builders.keySet().removeIf(id -> tree.get(id.mcc$modern()) != null);
    }

    /** Takes the advancements out with everything below them. */
    public void removeAll(Set<ResourceLocation> ids) {
        Set<net.minecraft.resources.ResourceLocation> names = new java.util.LinkedHashSet<>();
        for (ResourceLocation id : ids) names.add(id.mcc$modern());
        if (tree == null) ServerAdvancements1122.remove(names);
        else tree.remove(names);
    }

    public void clear() {
        if (tree == null) ServerAdvancements1122.clear();
        else tree.clear();
    }

    public void setListener(Listener listener) {
        mcc$modern().setListener(listener == null ? null : mcc$listener(listener));
    }

    /** A legacy listener as the game's tree listener (not a 1.12 method). */
    public static net.minecraft.advancements.AdvancementTree.Listener mcc$listener(Listener l) {
        return new net.minecraft.advancements.AdvancementTree.Listener() {
            @Override
            public void onAddAdvancementRoot(net.minecraft.advancements.AdvancementNode node) {
                l.rootAdvancementAdded(Advancement.mcc$of(node.holder()));
            }

            @Override
            public void onRemoveAdvancementRoot(net.minecraft.advancements.AdvancementNode node) {
                l.rootAdvancementRemoved(Advancement.mcc$of(node.holder()));
            }

            @Override
            public void onAddAdvancementTask(net.minecraft.advancements.AdvancementNode node) {
                l.nonRootAdvancementAdded(Advancement.mcc$of(node.holder()));
            }

            @Override
            public void onRemoveAdvancementTask(net.minecraft.advancements.AdvancementNode node) {
                l.nonRootAdvancementRemoved(Advancement.mcc$of(node.holder()));
            }

            @Override
            public void onAdvancementsCleared() {
                l.advancementsCleared();
            }
        };
    }

    private static final class Roots extends AbstractSet<Advancement> {
        private final net.minecraft.advancements.AdvancementTree tree;
        private final Set<net.minecraft.advancements.AdvancementNode> roots;

        @SuppressWarnings("unchecked")
        Roots(net.minecraft.advancements.AdvancementTree tree) {
            this.tree = tree;
            this.roots = (Set<net.minecraft.advancements.AdvancementNode>) tree.roots();
        }

        @Override
        public Iterator<Advancement> iterator() {
            Iterator<net.minecraft.advancements.AdvancementNode> it = roots.iterator();
            return new Iterator<>() {
                @Override
                public boolean hasNext() {
                    return it.hasNext();
                }

                @Override
                public Advancement next() {
                    return Advancement.mcc$of(it.next().holder());
                }

                @Override
                public void remove() {
                    it.remove();
                }
            };
        }

        @Override
        public int size() {
            return roots.size();
        }

        @Override
        public boolean add(Advancement advancement) {
            var node = advancement == null ? null : tree.get(advancement.mcc$modern().id());
            return node != null && roots.add(node);
        }

        @Override
        public void clear() {
            roots.clear();
        }
    }

    public interface Listener {
        void rootAdvancementAdded(Advancement advancement);

        void rootAdvancementRemoved(Advancement advancement);

        void nonRootAdvancementAdded(Advancement advancement);

        void nonRootAdvancementRemoved(Advancement advancement);

        void advancementsCleared();
    }
}
