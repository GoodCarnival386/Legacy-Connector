package org.kylepitcock.legacyconnector.v1_18_2.client.model;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.model.geometry.GeometryLoaderManager;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.18.2's {@code ModelLoaderRegistry} (Forge 41: {@code ModelEvent.RegisterGeometryLoaders}). NeoForge builds its table of geometry loaders at
 * the start of every model reload; mods of Forge 1.18.2 register theirs whenever they like (constructor, client setup, {@code ModelRegistryEvent}).
 * The layer keeps every loader and registers it at each reload ({@link #register}); one registered after a table was built is added to that table too,
 * so the reload in progress sees it. Like Forge 1.18.2, a loader is also a resource reload listener.
 */
public final class ModelLoaderRegistry1182 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.18.2");
    private static final Map<ResourceLocation, IModelLoader1182<?>> LOADERS = new LinkedHashMap<>();
    private static final List<IModelLoader1182<?>> LISTENERS_PENDING = new ArrayList<>();
    private static boolean listenersOpen = true;

    private ModelLoaderRegistry1182() {}

    public static synchronized void registerLoader(ResourceLocation id, IModelLoader1182<?> loader) {
        if (LOADERS.putIfAbsent(id, loader) != null) {
            LOG.warn("Model loader {} registered twice; the first one stays", id);
            return;
        }
        addToBuiltTable(id, loader);
        if (listenersOpen) {
            LISTENERS_PENDING.add(loader);
        } else if (Minecraft.getInstance() != null && Minecraft.getInstance().getResourceManager() instanceof ReloadableResourceManager manager) {
            manager.registerReloadListener(loader);
        }
    }

    /** {@code ModelLoaderRegistry.blockMaterial(String)}. */
    public static Material blockMaterial(String location) {
        return new Material(TextureAtlas.LOCATION_BLOCKS, ResourceLocation.parse(location));
    }

    /** {@code ModelLoaderRegistry.blockMaterial(ResourceLocation)}. */
    public static Material blockMaterial(ResourceLocation location) {
        return new Material(TextureAtlas.LOCATION_BLOCKS, location);
    }

    /** {@code ModelLoaderRegistry.resolveTexture(String, IModelConfiguration)}: a {@code #name} is the model's texture, anything else a block texture. */
    public static Material resolveTexture(String texture, IModelConfiguration1182 owner) {
        if (texture == null) return blockMaterial("minecraft:missingno");
        if (texture.startsWith("#")) return owner.resolveTexture(texture.substring(1));
        return blockMaterial(texture);
    }

    /** NeoForge's {@code RegisterGeometryLoaders} (once per model reload): every Forge 1.18.2 loader known so far. */
    public static synchronized void register(ModelEvent.RegisterGeometryLoaders event) {
        for (var entry : LOADERS.entrySet()) {
            try {
                event.register(entry.getKey(), wrap(entry.getValue()));
            } catch (IllegalArgumentException e) {
                LOG.warn("Model loader {} is registered by a native mod too; the native one stays", entry.getKey());
            }
        }
    }

    /** {@code RegisterClientReloadListenersEvent}: the loaders registered before it are reload listeners from the first reload on. */
    public static synchronized void registerListeners(RegisterClientReloadListenersEvent event) {
        for (IModelLoader1182<?> loader : LISTENERS_PENDING) event.registerReloadListener(loader);
        LISTENERS_PENDING.clear();
        listenersOpen = false;
    }

    private static IGeometryLoader<Geometry1182> wrap(IModelLoader1182<?> loader) {
        return (json, context) -> new Geometry1182(loader.read(context, json));
    }

    /** A loader registered after NeoForge built its table (a mod registering in {@code ModelRegistryEvent}): added to the table of this reload. */
    private static void addToBuiltTable(ResourceLocation id, IModelLoader1182<?> loader) {
        try {
            Field field = GeometryLoaderManager.class.getDeclaredField("LOADERS");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<ResourceLocation, IGeometryLoader<?>> built = (Map<ResourceLocation, IGeometryLoader<?>>) field.get(null);
            if (built == null || built.containsKey(id)) return;
            Map<ResourceLocation, IGeometryLoader<?>> copy = new LinkedHashMap<>(built);
            copy.put(id, wrap(loader));
            field.set(null, com.google.common.collect.ImmutableMap.copyOf(copy));
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.debug("Could not add model loader {} to the table of this reload ({}); it is registered from the next reload on", id, e.toString());
        }
    }
}
