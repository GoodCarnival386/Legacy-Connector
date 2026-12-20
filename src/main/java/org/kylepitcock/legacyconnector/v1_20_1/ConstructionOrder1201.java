package org.kylepitcock.legacyconnector.v1_20_1;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforgespi.language.IModInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mods of a pack built for 1.16 to 1.19 that are constructed before a mod they require has finished its own constructor. FML constructs mods in parallel
 * and waits only for dependencies declared with an ordering; addon mods of those versions declared none and read their base mod's state from their static
 * initialisers (an addon's packet channel asks the base mod's instance for its version, which the base mod's constructor sets near its end). On Forge the
 * base mod's constructor won that race; translated, it is slower and lost it, and the addon failed to construct. Each generated entry
 * ({@code ModConstructors1201}) waits here, before it constructs its mod, for the translated mods it requires to finish theirs ({@link #constructed}),
 * at most {@link #TIMEOUT_MS} each. Not for two mods that require each other (each would wait for the other), nor for a dependency NeoForge already orders.
 */
public final class ConstructionOrder1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Forge1201");
    static final long TIMEOUT_MS = org.kylepitcock.legacyconnector.core.flags.Flags.CONSTRUCTION_WAIT_MS.getInt(30_000);
    private static final Map<String, CompletableFuture<Void>> DONE = new ConcurrentHashMap<>();

    private ConstructionOrder1201() {
    }

    private static CompletableFuture<Void> future(String modId) {
        return DONE.computeIfAbsent(modId, k -> new CompletableFuture<>());
    }

    /** The mod's entry constructor has constructed it (or contained its failure) and registered its subscribers. */
    public static void constructed(String modId) {
        future(modId).complete(null);
    }

    /** Before a translated mod of 1.16 to 1.19 is constructed: wait for the translated mods it requires. */
    public static void awaitDependencies(String modId) {
        CONSTRUCTING.put(modId, Thread.currentThread());
        try {
            if ("1.20.1".equals(Forge1201Runtime.sourceVersion(modId))) return;
            List<String> deps = requiredTranslatedDependencies(modId);
            if (!deps.isEmpty()) await(modId, deps, TIMEOUT_MS);
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("Could not order the construction of {}: {}", modId, e.toString());
        }
    }

    /** The thread running each translated mod's entry constructor (a class that mod builds itself must not wait for it). */
    private static final Map<String, Thread> CONSTRUCTING = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> HAS_ENTRY = new ConcurrentHashMap<>();

    /**
     * A class another mod builds while mods are constructed, which reads in its constructor what its own mod's constructor set up (a recipe viewer
     * plugin, {@code RecipeViewerPlugins1201} in the loader): waits for the translated mod whose jar holds {@code type} to be constructed, at most
     * {@link #TIMEOUT_MS}. Returns at once when that mod is done, is not a translated mod, has no entry constructor that would finish, or is being
     * constructed on this very thread.
     */
    public static void awaitOwner(Class<?> type) {
        try {
            String mod = LoadGuard1201.translatedModOf(type);
            if (mod == null || future(mod).isDone() || CONSTRUCTING.get(mod) == Thread.currentThread()) return;
            if (!HAS_ENTRY.computeIfAbsent(mod, ConstructionOrder1201::hasEntry)) return;
            future(mod).get(TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            LOG.warn("{} is built without waiting for its mod's constructor, which did not finish within {} ms", type.getName(), TIMEOUT_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException | RuntimeException | LinkageError e) {
            LOG.debug("Could not wait for the mod of {}: {}", type.getName(), e.toString());
        }
    }

    /** The mod has an {@code @Mod} class, so a generated entry constructor completes its future ({@link #constructed}). */
    private static boolean hasEntry(String modId) {
        var file = net.neoforged.fml.ModList.get().getModFileById(modId);
        if (file == null) return false;
        var mod = org.objectweb.asm.Type.getType(net.neoforged.fml.common.Mod.class);
        return file.getFile().getScanResult().getAnnotations().stream()
                .anyMatch(a -> mod.equals(a.annotationType()) && modId.equals(a.annotationData().get("value")));
    }

    /** Waits for each of {@code deps} to be constructed, at most {@code timeoutMs} each; a dependency that never answers is logged and passed over. */
    static void await(String modId, Collection<String> deps, long timeoutMs) {
        for (String dep : deps) {
            try {
                // CompletableFuture's wait is a managed block: a fork-join worker waiting here lets the pool start another worker for the dependency
                future(dep).get(timeoutMs, TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                LOG.warn("Mod {} is constructed without waiting for {}, which it requires: {} was not constructed within {} ms", modId, dep, dep, timeoutMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (java.util.concurrent.ExecutionException e) {
                // never completed exceptionally
            }
        }
    }

    /** The translated mods {@code modId} requires, without an ordering NeoForge already keeps, and not requiring {@code modId} back. */
    private static List<String> requiredTranslatedDependencies(String modId) {
        List<String> out = new ArrayList<>();
        IModInfo info = info(modId);
        if (info == null) return out;
        for (IModInfo.ModVersion dep : info.getDependencies()) {
            String target = dep.getModId();
            if (dep.getType() != IModInfo.DependencyType.REQUIRED || target.equals(modId)) continue;
            if (dep.getOrdering() == IModInfo.Ordering.AFTER || !Forge1201Runtime.modIds().contains(target)) continue;
            if (requires(info(target), modId)) continue;
            out.add(target);
        }
        return out;
    }

    private static boolean requires(IModInfo info, String modId) {
        if (info == null) return false;
        for (IModInfo.ModVersion dep : info.getDependencies()) {
            if (dep.getModId().equals(modId) && dep.getType() == IModInfo.DependencyType.REQUIRED) return true;
        }
        return false;
    }

    private static IModInfo info(String modId) {
        for (IModInfo m : LoadingModList.get().getMods()) if (m.getModId().equals(modId)) return m;
        return null;
    }

    /** Tests: forgets every mod's state. */
    static void reset() {
        DONE.clear();
        CONSTRUCTING.clear();
        HAS_ENTRY.clear();
    }
}
