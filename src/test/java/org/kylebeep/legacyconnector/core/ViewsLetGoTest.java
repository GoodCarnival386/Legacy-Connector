package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.ref.WeakReference;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** Views that hold their own key: a map with weak keys alone keeps such an entry, and the world behind it, for the whole game. */
class ViewsLetGoTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static boolean collected(WeakReference<?> ref) throws InterruptedException {
        for (int i = 0; i < 50 && ref.get() != null; i++) {
            System.gc();
            Thread.sleep(20);
        }
        return ref.get() == null;
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Class<?> owner, String name) throws ReflectiveOperationException {
        var f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(null);
    }

    /** An inventory that answers nothing. */
    private static <T> T inventory(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(ViewsLetGoTest.class.getClassLoader(), new Class<?>[] {type}, (p, m, a) -> switch (m.getName()) {
            case "hashCode" -> System.identityHashCode(p);
            case "equals" -> p == a[0];
            case "toString" -> type.getName();
            default -> null;
        }));
    }

    private static <T> void inventoryGoes(Class<T> type, Function<T, ?> view) throws InterruptedException {
        T inventory = inventory(type);
        Object held = view.apply(inventory);
        System.gc();
        assertSame(held, view.apply(inventory), "one view while somebody holds it");
        var ref = new WeakReference<>(inventory);
        held = null;
        inventory = null;
        assertTrue(collected(ref), "the view of " + type.getName() + " holds its inventory");
    }

    @Test
    void anInventoryGoesWithItsUsers() throws Exception {
        inventoryGoes(legacyconnector.v1_7_10.net.minecraft.inventory.IInventory.class, org.kylebeep.legacyconnector.v1_7_10.gui.LegacyInventoryContainer::of);
        inventoryGoes(legacyconnector.v1_12_2.net.minecraft.inventory.IInventory.class, org.kylebeep.legacyconnector.v1_12_2.gui.LegacyInventory1122::of);
    }

    /** Mods make slots on no inventory at all (Thermal Expansion's augment slots); the window has to open all the same. */
    @Test
    void aSlotMayStandOnNoInventory() {
        List<net.minecraft.world.Container> none = List.of(org.kylebeep.legacyconnector.v1_7_10.gui.LegacyInventoryContainer.of(null),
                org.kylebeep.legacyconnector.v1_12_2.gui.LegacyInventory1122.of(null));
        for (var view : none) {
            assertEquals(0, view.getContainerSize());
            assertTrue(view.isEmpty());
            assertTrue(view.getItem(0).isEmpty());
            assertTrue(view.removeItem(0, 1).isEmpty());
            view.setItem(0, net.minecraft.world.item.ItemStack.EMPTY);
            view.setChanged();
            view.clearContent();
        }
    }

    @Test
    void aWorldBorderGoesWithItsWorldAndKeepsTheListenersOfAMod() throws Exception {
        var border = new net.minecraft.world.level.border.WorldBorder();
        var listener = inventory(legacyconnector.v1_12_2.net.minecraft.world.border.IBorderListener.class);
        legacyconnector.v1_12_2.net.minecraft.world.border.WorldBorder.mcc$of(border).addListener(listener);
        for (int i = 0; i < 3; i++) System.gc();
        assertEquals(List.of(listener), legacyconnector.v1_12_2.net.minecraft.world.border.WorldBorder.mcc$of(border).getListeners());
        var ref = new WeakReference<>(border);
        border = null;
        assertTrue(collected(ref), "the view of a border holds it");
    }

    private static void entryGoes(Class<?> owner, String name) throws Exception {
        Map<Object, Object> views = field(owner, name);
        Object key = new Object();
        views.put(key, new Object[] {key});
        var ref = new WeakReference<>(key);
        key = null;
        assertTrue(collected(ref), owner.getName() + "." + name);
    }

    @Test
    void whatHooksAreGivenForAPlayerOrAGoalGoesWithIt() throws Exception {
        entryGoes(org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites.class, "HANDLERS");
        entryGoes(org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyPathing.class, "TASKS");
    }

    @Test
    void aStoppedServerLeavesNoListenThreadAndNoRegistries() throws Exception {
        Map<Object, Object> threads = field(legacyconnector.v1_6_4.forward.Forward164.class, "LISTEN_THREADS");
        threads.put(this, "thread");
        var stem = org.kylebeep.legacyconnector.v1_19_2.migrate.RegistryOps1192.class.getDeclaredField("lastStem");
        stem.setAccessible(true);
        stem.set(null, Allocated.of(net.minecraft.server.WorldStem.class));
        assertNotNull(stem.get(null));
        WorldStateReset.serverStopped();
        assertTrue(threads.isEmpty());
        assertNull(stem.get(null));
    }

    @Test
    void theItemListManagersOfALeftWorldsWindowsGo() throws Exception {
        Map<Object, Object> managers = field(legacyconnector.v1_7_10.codechicken.nei.forge.GuiContainerManager.class, "MANAGERS");
        managers.put(this, "manager");
        WorldStateReset.clientLoggedOut();
        assertTrue(managers.isEmpty());
    }

    @Test
    void anUnloadedLevelLeavesNoBetaBlockEntities() throws Exception {
        Map<Object, Object> loaded = field(org.kylebeep.legacyconnector.vb1_7_3.LegacyB173BlockEntity.class, "LOADED");
        ServerLevel level = Allocated.of(ServerLevel.class);
        loaded.put(level, new java.util.HashSet<>());
        List<Consumer<LevelAccessor>> actions = field(LevelReleases.class, "LEVEL_ACTIONS");
        for (var action : actions) {
            try {
                action.accept(level);
            } catch (RuntimeException | LinkageError e) {
                // an action of another version that reads more of the level than this empty one has
            }
        }
        assertTrue(loaded.isEmpty());
    }
}
