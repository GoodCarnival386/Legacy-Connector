package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

/**
 * Stand-in for 1.20.1's {@code LevelRenderer.RenderChunkInfo}, the entries of {@code LevelRenderer.renderChunksInFrustum} (the sections drawn this frame).
 * 1.21.1 removed the class and keeps the sections themselves in {@code visibleSections}. Mods read the list to draw their own things per visible section
 * (block entities of a section: {@code info.chunk.getCompiledChunk().getRenderableBlockEntities()}); the class is renamed to this one and the field read
 * answers {@link #inFrustum}. Only {@code chunk} is kept: the culling graph's directions and step have no 1.21.1 counterpart on a visible section.
 * With a renderer that replaces vanilla's section rendering (Sodium, as Embeddium in 1.20.1), vanilla's list is empty and so is this one.
 */
public final class ClientRenderChunkInfo1201 {
    public final SectionRenderDispatcher.RenderSection chunk;

    public ClientRenderChunkInfo1201(SectionRenderDispatcher.RenderSection chunk) {
        this.chunk = chunk;
    }

    private static final MethodHandle VISIBLE_SECTIONS = visibleSections();

    private static MethodHandle visibleSections() {
        try {
            Field f = LevelRenderer.class.getDeclaredField("visibleSections");
            f.setAccessible(true);
            return MethodHandles.lookup().unreflectGetter(f);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** {@code levelRenderer.renderChunksInFrustum}: the sections 1.21.1 draws this frame, each as a 1.20.1 entry (a fresh list, read once per call). */
    @SuppressWarnings("unchecked")
    public static ObjectArrayList<ClientRenderChunkInfo1201> inFrustum(LevelRenderer renderer) {
        ObjectArrayList<ClientRenderChunkInfo1201> out = new ObjectArrayList<>();
        if (renderer == null || VISIBLE_SECTIONS == null) return out;
        try {
            ObjectArrayList<SectionRenderDispatcher.RenderSection> sections = (ObjectArrayList<SectionRenderDispatcher.RenderSection>) VISIBLE_SECTIONS.invoke(renderer);
            if (sections == null) return out;
            out.ensureCapacity(sections.size());
            for (SectionRenderDispatcher.RenderSection section : sections) out.add(new ClientRenderChunkInfo1201(section));
        } catch (Throwable ignored) {
            // the field moved: nothing drawn this frame for the mod, as with a replacing renderer
        }
        return out;
    }
}
