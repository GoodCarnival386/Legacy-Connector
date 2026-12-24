package org.kylebeep.legacyconnector.v1_11_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.PersistentRegistryManager;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryInternal;
import legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryBuilder;
import legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's own registry with an add callback: the callback runs once per entry and keeps its map in the registry. */
class RegistryCallback1112Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    public static class Page extends IForgeRegistryEntry.Impl<Page> {}

    public static class Leaf extends IForgeRegistryEntry.Impl<Leaf> {}

    /** What the loader's bridge does for a callback of the 1.10 shape. */
    private static final class Added<T extends IForgeRegistryEntry<T>> implements IForgeRegistry.AddCallback<T> {
        final List<Integer> ids = new ArrayList<>();
        final List<T> entries = new ArrayList<>();
        final Map<T, Integer> own = new HashMap<>();
        boolean known;

        @Override
        @SuppressWarnings("unchecked")
        public void onAdd(IForgeRegistryInternal<T> owner, RegistryManager stage, int id, T obj, T oldObj) {
            ids.add(id);
            entries.add(obj);
            known = owner.containsValue(obj);
            own.put(obj, id);
            Redirects1112.slaveMaps(owner).put(new ResourceLocation("callbacktest", "ids"), own);
        }
    }

    private static <T extends IForgeRegistryEntry<T>> void check(IForgeRegistry<T> registry, Added<T> added, T first) {
        registry.register(first);
        assertEquals(List.of(0), added.ids);
        assertEquals(1, added.entries.size());
        assertSame(first, added.entries.get(0));
        assertTrue(added.known, "the entry is in the registry before the callback runs");
        assertSame(added.own, registry.getSlaveMap(new ResourceLocation("callbacktest", "ids"), Map.class));
        assertEquals(List.of(first), registry.getValues());
    }

    @Test
    void aRegistryOfTheBuilder() {
        Added<Page> added = new Added<>();
        IForgeRegistry<Page> pages = new RegistryBuilder<Page>().setName(new ResourceLocation("callbacktest", "pages")).setType(Page.class).setIDRange(0, 1024).add(added).create();
        check(pages, added, new Page().setRegistryName(new ResourceLocation("callbacktest", "first")));
    }

    public static class Note extends IForgeRegistryEntry.Impl<Note> {}

    /** Callbacks that only have an older Forge's method: the registry works without them. */
    @Test
    void callbacksOfAShapeWithoutABridge() {
        int[] asked = {0};
        IForgeRegistry.AddCallback<Note> add = (owner, stage, id, obj, old) -> {
            asked[0]++;
            throw new AbstractMethodError("onAdd");
        };
        IForgeRegistry.CreateCallback<Note> create = (owner, stage) -> {
            asked[0]++;
            throw new AbstractMethodError("onCreate");
        };
        IForgeRegistry<Note> notes = new RegistryBuilder<Note>().setName(new ResourceLocation("callbacktest", "notes")).setType(Note.class).add(add).add(create).create();
        notes.register(new Note().setRegistryName(new ResourceLocation("callbacktest", "first")));
        notes.register(new Note().setRegistryName(new ResourceLocation("callbacktest", "second")));
        assertEquals(2, notes.getValues().size());
        assertEquals(2, asked[0]);
    }

    @Test
    void aRegistryOfThePersistentRegistryManager() {
        Added<Leaf> added = new Added<>();
        IForgeRegistry<Leaf> leaves = PersistentRegistryManager.createRegistry(new ResourceLocation("callbacktest", "leaves"), Leaf.class, null, 0, 1024, false, added, null, null);
        check(leaves, added, new Leaf().setRegistryName(new ResourceLocation("callbacktest", "first")));
    }
}
