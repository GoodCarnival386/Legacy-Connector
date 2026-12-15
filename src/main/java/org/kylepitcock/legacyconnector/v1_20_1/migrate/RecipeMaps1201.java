package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import java.lang.reflect.Field;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * The two recipe maps of a 1.20.1 {@code RecipeManager} as live views of the 1.21.1 manager: {@code recipes} (type to id to recipe) and {@code byName}
 * (id to recipe). 1.20.1 code wrote into them after a data load (a library adding its code-built recipes: it made the maps mutable, then put each
 * recipe into {@code recipes.computeIfAbsent(type, ...)} and {@code byName}). 1.21.1 keeps {@link RecipeHolder}s in an immutable multimap and map, so a
 * write through these views becomes a holder in the manager's own collections (made mutable copies on the first write), and both stay consistent.
 * A read answers the recipes themselves, as 1.20.1 did.
 */
public final class RecipeMaps1201 {
    private RecipeMaps1201() {}

    private static final Field BY_TYPE = field("byType");
    private static final Field BY_NAME = field("byName");

    private static Field field(String name) {
        try {
            Field f = RecipeManager.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Legacy Connector: RecipeManager has no field " + name, e);
        }
    }

    @SuppressWarnings("unchecked")
    static Multimap<RecipeType<?>, RecipeHolder<?>> byType(RecipeManager manager) {
        try {
            return (Multimap<RecipeType<?>, RecipeHolder<?>>) BY_TYPE.get(manager);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static Map<ResourceLocation, RecipeHolder<?>> byName(RecipeManager manager) {
        try {
            return (Map<ResourceLocation, RecipeHolder<?>>) BY_NAME.get(manager);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The manager's collections as mutable copies (once per data load: a load or {@code replaceRecipes} puts immutable ones back). */
    private static void mutable(RecipeManager manager) {
        try {
            Object type = BY_TYPE.get(manager);
            if (!(type instanceof LinkedHashMultimap)) BY_TYPE.set(manager, LinkedHashMultimap.create(byType(manager)));
            Object name = BY_NAME.get(manager);
            if (!(name instanceof LinkedHashMap)) BY_NAME.set(manager, new LinkedHashMap<>(byName(manager)));
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Adds or replaces the recipe under {@code id}; answers the recipe it replaced, or null. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static synchronized Recipe<?> put(RecipeManager manager, ResourceLocation id, Recipe<?> recipe) {
        if (id == null || recipe == null) return null;
        mutable(manager);
        RecipeHolder<?> holder = new RecipeHolder(id, recipe);
        RecipeHolder<?> old = byName(manager).put(id, holder);
        if (old != null) byType(manager).remove(old.value().getType(), old);
        byType(manager).put(recipe.getType(), holder);
        return old == null ? null : old.value();
    }

    static synchronized Recipe<?> remove(RecipeManager manager, Object id) {
        if (!(id instanceof ResourceLocation) || !byName(manager).containsKey(id)) return null;
        mutable(manager);
        RecipeHolder<?> old = byName(manager).remove(id);
        if (old == null) return null;
        byType(manager).remove(old.value().getType(), old);
        return old.value();
    }

    /** A recipe a 1.20.1 map held: the recipe itself, or a holder put there by code that already knew the 1.21.1 shape. */
    private static Recipe<?> recipeOf(Object value) {
        return value instanceof RecipeHolder<?> h ? h.value() : value instanceof Recipe<?> r ? r : null;
    }

    /** {@code RecipeManager.byName} read by 1.20.1 code: id to recipe, written through to the manager. */
    public static Map<ResourceLocation, Recipe<?>> byNameView(RecipeManager manager) {
        return new IdView(manager, null);
    }

    /**
     * {@code RecipeManager.byName = map} written by 1.20.1 code: the manager holds exactly these recipes ({@code new HashMap<>(manager.byName)}, a mutable copy,
     * so nothing changes). Values may be recipes or holders.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void setByName(RecipeManager manager, Map<?, ?> map) {
        if (map instanceof IdView v && v.manager == manager && v.type == null) return;
        List<RecipeHolder<?>> holders = new ArrayList<>();
        for (Map.Entry<?, ?> e : map.entrySet()) {
            Recipe<?> r = recipeOf(e.getValue());
            if (e.getKey() instanceof ResourceLocation id && r != null) holders.add(new RecipeHolder(id, r));
        }
        manager.replaceRecipes(holders);
        mutable(manager);
    }

    /** {@code RecipeManager.recipes} read by 1.20.1 code: type to (id to recipe), written through to the manager. */
    public static Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipesView(RecipeManager manager) {
        return new TypeView(manager);
    }

    /** The recipes of one type (or of every type, {@code type == null}) by id. */
    static final class IdView extends AbstractMap<ResourceLocation, Recipe<?>> {
        final RecipeManager manager;
        final RecipeType<?> type;

        IdView(RecipeManager manager, RecipeType<?> type) {
            this.manager = manager;
            this.type = type;
        }

        private RecipeHolder<?> holder(Object id) {
            RecipeHolder<?> h = byName(manager).get(id);
            return h != null && (type == null || h.value().getType() == type) ? h : null;
        }

        @Override
        public Recipe<?> get(Object id) {
            RecipeHolder<?> h = holder(id);
            return h == null ? null : h.value();
        }

        @Override
        public boolean containsKey(Object id) {
            return holder(id) != null;
        }

        @Override
        public Recipe<?> put(ResourceLocation id, Recipe<?> recipe) {
            Recipe<?> r = recipeOf(recipe);
            if (r == null) throw new IllegalArgumentException("not a recipe: " + recipe);
            return RecipeMaps1201.put(manager, id, r);
        }

        @Override
        public Recipe<?> remove(Object id) {
            return holder(id) == null ? null : RecipeMaps1201.remove(manager, id);
        }

        @Override
        public int size() {
            return type == null ? byName(manager).size() : byType(manager).get(type).size();
        }

        @Override
        public Set<Entry<ResourceLocation, Recipe<?>>> entrySet() {
            return new AbstractSet<>() {
                @Override
                public Iterator<Entry<ResourceLocation, Recipe<?>>> iterator() {
                    Iterator<RecipeHolder<?>> it = new ArrayList<>(type == null ? byName(manager).values() : byType(manager).get(type)).iterator();
                    return new Iterator<>() {
                        RecipeHolder<?> last;

                        @Override
                        public boolean hasNext() {
                            return it.hasNext();
                        }

                        @Override
                        public Entry<ResourceLocation, Recipe<?>> next() {
                            last = it.next();
                            return new SimpleImmutableEntry<>(last.id(), last.value());
                        }

                        @Override
                        public void remove() {
                            if (last == null) throw new IllegalStateException();
                            RecipeMaps1201.remove(manager, last.id());
                            last = null;
                        }
                    };
                }

                @Override
                public int size() {
                    return IdView.this.size();
                }
            };
        }
    }

    /** Type to the {@link IdView} of that type; a type without recipes answers an empty, writable view through {@code computeIfAbsent}. */
    static final class TypeView extends AbstractMap<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> {
        final RecipeManager manager;

        TypeView(RecipeManager manager) {
            this.manager = manager;
        }

        @Override
        public Map<ResourceLocation, Recipe<?>> get(Object type) {
            return type instanceof RecipeType<?> t && byType(manager).containsKey(t) ? new IdView(manager, t) : null;
        }

        @Override
        public boolean containsKey(Object type) {
            return type instanceof RecipeType<?> t && byType(manager).containsKey(t);
        }

        @Override
        public Map<ResourceLocation, Recipe<?>> computeIfAbsent(RecipeType<?> type,
                java.util.function.Function<? super RecipeType<?>, ? extends Map<ResourceLocation, Recipe<?>>> ignored) {
            return new IdView(manager, type);
        }

        /** {@code recipes.put(type, map)}: the type's recipes become those of the map (a mutable copy of the type's own map changes nothing). */
        @Override
        public Map<ResourceLocation, Recipe<?>> put(RecipeType<?> type, Map<ResourceLocation, Recipe<?>> map) {
            if (map instanceof IdView v && v.manager == manager && v.type == type) return v;
            Map<ResourceLocation, Recipe<?>> before = get(type);
            Map<ResourceLocation, Recipe<?>> snapshot = before == null ? null : new LinkedHashMap<>(before);
            Set<ResourceLocation> keep = new java.util.HashSet<>();
            for (Map.Entry<ResourceLocation, Recipe<?>> e : map.entrySet()) {
                Recipe<?> r = recipeOf(e.getValue());
                if (e.getKey() == null || r == null) continue;
                keep.add(e.getKey());
                if (before == null || before.get(e.getKey()) != r) RecipeMaps1201.put(manager, e.getKey(), r);
            }
            if (snapshot != null) for (ResourceLocation id : snapshot.keySet()) if (!keep.contains(id)) RecipeMaps1201.remove(manager, id);
            return snapshot;
        }

        @Override
        public Map<ResourceLocation, Recipe<?>> remove(Object type) {
            Map<ResourceLocation, Recipe<?>> before = get(type);
            if (before == null) return null;
            Map<ResourceLocation, Recipe<?>> snapshot = new LinkedHashMap<>(before);
            for (ResourceLocation id : snapshot.keySet()) RecipeMaps1201.remove(manager, id);
            return snapshot;
        }

        @Override
        public Set<Entry<RecipeType<?>, Map<ResourceLocation, Recipe<?>>>> entrySet() {
            return new AbstractSet<>() {
                @Override
                public Iterator<Entry<RecipeType<?>, Map<ResourceLocation, Recipe<?>>>> iterator() {
                    Iterator<RecipeType<?>> it = new ArrayList<>(byType(manager).keySet()).iterator();
                    return new Iterator<>() {
                        @Override
                        public boolean hasNext() {
                            return it.hasNext();
                        }

                        @Override
                        public Entry<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> next() {
                            RecipeType<?> t = it.next();
                            return new SimpleImmutableEntry<>(t, new IdView(manager, t));
                        }
                    };
                }

                @Override
                public int size() {
                    return byType(manager).keySet().size();
                }
            };
        }
    }
}
