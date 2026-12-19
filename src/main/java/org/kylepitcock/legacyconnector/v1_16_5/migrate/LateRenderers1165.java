package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * A renderer a 1.16 mod binds after the game built its renderers. 1.21.1 builds the entity and block entity renderers from vanilla's provider maps
 * when resources reload ({@code EntityRenderDispatcher}/{@code BlockEntityRenderDispatcher.onResourceManagerReload}); Forge 36 mods bind theirs in
 * {@code FMLClientSetupEvent} or later, which can come after that build. The provider then also goes into the live dispatcher, built with the context
 * the dispatcher's own reload gives (the game's renderers, models and font), on the render thread, so the renderer draws without waiting for the next
 * reload; the next reload builds it again from the provider map like every other. A dispatcher that has not built its renderers yet, or that already
 * has one for the type (a reload since the binding), is left alone. Other mods' {@code EntityRenderersEvent.AddLayers} listeners reach such a renderer
 * at that next reload (the event covers every renderer at once; posting it again would add their layers to the others twice).
 */
public final class LateRenderers1165 {
    private LateRenderers1165() {}

    /** The dispatcher's map with the new renderer added, or null when there is nothing to add (not built yet, or the type has one). */
    static <K, V> Map<K, V> with(Map<K, V> built, K key, Supplier<? extends V> renderer) {
        if (built.isEmpty() || built.containsKey(key)) return null;
        return ImmutableMap.<K, V>builder().putAll(built).put(key, renderer.get()).build();
    }

    static void entity(EntityType<?> type, EntityRendererProvider<?> provider) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        mc.execute(() -> {
            EntityRenderDispatcher d = mc.getEntityRenderDispatcher();
            var next = with(d.renderers, type, () -> provider.create(new EntityRendererProvider.Context(d, mc.getItemRenderer(), mc.getBlockRenderer(),
                    d.getItemInHandRenderer(), mc.getResourceManager(), mc.getEntityModels(), mc.font)));
            if (next != null) d.renderers = next;
        });
    }

    static void blockEntity(BlockEntityType<?> type, BlockEntityRendererProvider<?> provider) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        mc.execute(() -> {
            BlockEntityRenderDispatcher d = mc.getBlockEntityRenderDispatcher();
            var next = with(d.renderers, type, () -> provider.create(new BlockEntityRendererProvider.Context(d, mc.getBlockRenderer(), mc.getItemRenderer(),
                    mc.getEntityRenderDispatcher(), mc.getEntityModels(), mc.font)));
            if (next != null) d.renderers = next;
        });
    }
}
