package org.kylepitcock.legacyconnector.v1_19_2.compat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.jetbrains.annotations.Nullable;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyCreativeModeTab1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Tabs1192;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * LibX 4 (1.19.2) mods on the native LibX 6 (forward/1.19.2/lib-calls.tsv). LibX 4's {@code ModX} held the mod's creative tab, given to the
 * {@code ModX(CreativeModeTab)} / {@code ModXRegistration(CreativeModeTab)} constructor, and its base classes put what they made into it: {@code ItemBase}
 * (the item's properties), {@code BlockBase} and the decoration blocks (their block items). LibX 6 has no tab there; mods build their own. Here:
 * <ul>
 *   <li>the old constructor is the no-argument one, followed by {@link #rememberTab}, which keeps the tab per mod;</li>
 *   <li>{@code ModX.tab} reads ({@link #tab}) answer the kept tab;</li>
 *   <li>after common setup every item of that mod made by a LibX base class (an {@code ItemBase}, or the block item of a block whose class comes from
 *   LibX's base packages) that has no tab of its own takes the kept tab, as LibX 4 gave it.</li>
 * </ul>
 * Fluid buckets of LibX 4's {@code FluidBase} are not covered (LibX 6 builds them differently).
 */
public final class LibX1192 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");
    private static final String BASE = "org.moddingx.libx.base.";
    private static final String ITEM_BASE = BASE + "ItemBase";
    private static final String MOD_X = "org.moddingx.libx.mod.ModX";
    private static final Map<String, LegacyCreativeModeTab1192> TABS = new ConcurrentHashMap<>();
    private static final Map<Object, LegacyCreativeModeTab1192> BY_MOD = new ConcurrentHashMap<>();
    private static volatile boolean hooked;

    private LibX1192() {}

    /** After {@code ModXRegistration()} of a mod that passed a tab: the tab is the mod's ({@code ModX.modid}). */
    public static void rememberTab(Object mod, Object tab) {
        if (!(tab instanceof LegacyCreativeModeTab1192 t) || mod == null) return;
        BY_MOD.put(mod, t);
        String id = modid(mod);
        if (id != null) TABS.put(id, t);
        hook();
    }

    /** {@code ModX.tab}: the tab the mod gave its constructor, or null (LibX 4's field held null for a mod without one). */
    @Nullable
    public static LegacyCreativeModeTab1192 tab(Object mod) {
        return mod == null ? null : BY_MOD.get(mod);
    }

    @Nullable
    private static String modid(Object mod) {
        for (Class<?> c = mod.getClass(); c != null; c = c.getSuperclass()) {
            if (!c.getName().equals(MOD_X)) continue;
            try {
                java.lang.reflect.Field f = c.getDeclaredField("modid");
                f.setAccessible(true);
                return (String) f.get(mod);
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    private static void hook() {
        if (hooked) return;
        synchronized (LibX1192.class) {
            if (hooked) return;
            hooked = true;
            IEventBus bus = null;
            try {
                ModList list = ModList.get();
                if (list != null) bus = list.getModContainerById("legacyconnector").map(ModContainer::getEventBus).orElse(null);
            } catch (RuntimeException | LinkageError e) {
                LOG.debug("LibX 1.19.2 tabs: no mod bus ({})", e.toString());
            }
            if (bus != null) bus.addListener(LibX1192::onSetup);
        }
    }

    static void onSetup(FMLCommonSetupEvent event) {
        int n = assign();
        if (n > 0) LOG.info("LibX 1.19.2 mods: {} item(s) made by LibX base classes put in their mod's creative tab", n);
    }

    /** Every item of a mod with a kept tab, made by a LibX base class and without a tab of its own, takes the mod's tab. */
    static int assign() {
        int n = 0;
        for (var e : BuiltInRegistries.ITEM.entrySet()) {
            LegacyCreativeModeTab1192 tab = TABS.get(e.getKey().location().getNamespace());
            if (tab == null) continue;
            Item item = e.getValue();
            if (!madeByLibX(item) || !(item instanceof Tabs1192.Category c) || c.legacyconnector$category() != null) continue;
            c.legacyconnector$setCategory(tab);
            n++;
        }
        return n;
    }

    static boolean madeByLibX(Item item) {
        if (extendsName(item.getClass(), ITEM_BASE)) return true;
        return item instanceof BlockItem b && fromBase(b.getBlock().getClass());
    }

    private static boolean extendsName(Class<?> c, String name) {
        for (; c != null; c = c.getSuperclass()) if (c.getName().equals(name)) return true;
        return false;
    }

    private static boolean fromBase(Class<?> c) {
        for (; c != null; c = c.getSuperclass()) if (c.getName().startsWith(BASE)) return true;
        return false;
    }
}
