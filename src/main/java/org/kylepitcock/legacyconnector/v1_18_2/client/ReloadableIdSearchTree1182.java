package org.kylepitcock.legacyconnector.v1_18_2.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.searchtree.IdSearchTree;
import net.minecraft.client.searchtree.SearchTree;
import net.minecraft.resources.ResourceLocation;

/**
 * {@code ReloadableIdSearchTree} of Minecraft 1.16 to 1.18.2 (mc-classes.tsv renames it to this class for those jars; 1.19 made search trees immutable):
 * a search tree that values are added to and that answers searches by id ({@code namespace:path} parts) after a refresh. Built on 1.21.1's
 * {@link IdSearchTree}; a refresh rebuilds it from the values added so far, and a search finds what the last refresh saw, as in 1.18.2.
 */
public class ReloadableIdSearchTree1182<T> implements SearchTree<T> {
    protected final Function<T, Stream<ResourceLocation>> idGetter;
    private final List<T> contents = new ArrayList<>();
    private volatile SearchTree<T> tree = SearchTree.empty();

    public ReloadableIdSearchTree1182(Function<T, Stream<ResourceLocation>> idGetter) {
        this.idGetter = idGetter;
    }

    /** {@code add(value)}: the value is found once the tree is refreshed. */
    public synchronized void add(T value) {
        this.contents.add(value);
    }

    /** {@code refresh()}: the search answers the values added so far. */
    public synchronized void refresh() {
        this.tree = new IdSearchTree<>(this.idGetter, List.copyOf(this.contents));
    }

    @Override
    public List<T> search(String query) {
        return this.tree.search(query);
    }
}
