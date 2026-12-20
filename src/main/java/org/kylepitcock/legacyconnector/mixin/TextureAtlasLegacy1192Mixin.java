package org.kylepitcock.legacyconnector.mixin;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Collection;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.texture.Stitcher;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.PngInfo1165;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyAtlasPoints1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacySpriteInfo1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.TextureResources1192;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Puts back two points of Minecraft 1.19.2's atlas loading (mixin-targets.tsv E rows) for legacy mixins into them; 1.19.3 moved the loading into
 * {@code SpriteLoader}, which calls them through {@link LegacyAtlasPoints1192} when a legacy mixin applied to the atlas
 * ({@code LegacyMixinPlugin.LEGACY_TEXTURE_ATLAS}; {@code SpriteLoaderLegacy1201Mixin}).
 * <ul>
 * <li>{@code lambda$getBasicSpriteInfos$2(name, resourceManager, queue)}: 1.19.2 read one texture's PNG header and animation section and queued its
 * {@code TextureAtlasSprite.Info} (the frame size). The copy has 1.19.2's locals in their order (file, resource, PNG info, animation, frame size, info)
 * and reads the resource the 1.21.1 atlas source found; the loader uses the queued info's frame size.</li>
 * <li>{@code getLoadedSprites(resourceManager, stitcher, mipLevel)}: its result was the atlas's stitched sprites; it answers the 1.21.1 ones, and the
 * loader keeps any sprite a mixin put in their place.</li>
 * <li>{@code getBasicSpriteInfos(resourceManager, names)}, 1.19.2's loop over the per-texture step, and {@code getResourceLocation(name)}, a texture's
 * file: a library's variant for a performance mod's atlas code injects at the loop's return and reads each texture's metadata through the file lookup
 * (Fusion's for ModernFix). The loader reaches the per-texture step through the loop, one texture at a time, with the atlas load's resource manager
 * answering the texture's 1.19.2 file with the resource the 1.21.1 source found ({@code TextureResources1192}: a sprite name need not be a file now);
 * the calls are serialized per atlas (mixins keep what they gather in plain maps of the atlas).</li>
 * </ul>
 */
@Mixin(value = TextureAtlas.class, priority = 100)
public abstract class TextureAtlasLegacy1192Mixin implements LegacyAtlasPoints1192 {
    @Unique
    private static final Logger LC$LOGGER = LogUtils.getLogger();
    /** The resource the 1.21.1 atlas source found for the texture being read on this thread. */
    @Unique
    private static final ThreadLocal<Resource> LC$RESOURCE = new ThreadLocal<>();

    @Unique
    private List<TextureAtlasSprite> lc$stitched;

    @Override
    @Nullable
    public LegacySpriteInfo1192 legacyconnector$spriteInfo(ResourceLocation name, Resource resource, @Nullable ResourceManager resourceManager) {
        LC$RESOURCE.set(resource);
        try {
            Collection<LegacySpriteInfo1192> infos;
            synchronized (this) {
                // the texture's 1.19.2 file is the resource the 1.21.1 atlas source found (its sprite name need not be a file now)
                infos = getBasicSpriteInfos(new TextureResources1192(resourceManager, getResourceLocation(name), resource), Set.of(name));
            }
            return infos == null || infos.isEmpty() ? null : infos.iterator().next();
        } finally {
            LC$RESOURCE.remove();
        }
    }

    /** 1.19.2 {@code getBasicSpriteInfos}: each texture's info through the per-texture step (see the class comment). */
    private Collection<LegacySpriteInfo1192> getBasicSpriteInfos(ResourceManager resourceManager, Set<ResourceLocation> names) {
        Queue<LegacySpriteInfo1192> queue = new ConcurrentLinkedQueue<>();
        for (ResourceLocation name : names) lambda$getBasicSpriteInfos$2(name, resourceManager, queue);
        return queue;
    }

    /** 1.19.2 {@code getResourceLocation}: the texture's file. */
    private ResourceLocation getResourceLocation(ResourceLocation name) {
        return name.withPath(path -> "textures/" + path + ".png");
    }

    @Override
    public List<TextureAtlasSprite> legacyconnector$loadedSprites(List<TextureAtlasSprite> stitched, Stitcher<?> stitcher, int mipLevel) {
        lc$stitched = stitched;
        try {
            return getLoadedSprites(null, stitcher, mipLevel);
        } finally {
            lc$stitched = null;
        }
    }

    /** 1.19.2 {@code getBasicSpriteInfos}' per-texture step: see the class comment. */
    private void lambda$getBasicSpriteInfos$2(ResourceLocation name, ResourceManager resourceManager, Queue<LegacySpriteInfo1192> queue) {
        ResourceLocation file = getResourceLocation(name);
        Optional<Resource> optional = lc$resource(resourceManager, file);
        if (optional.isEmpty()) {
            LC$LOGGER.error("Using missing texture, file {} not found", file);
            return;
        }
        Resource resource = optional.get();
        PngInfo1165 pnginfo = lc$png(file, resource);
        if (pnginfo == null) return;
        AnimationMetadataSection animationmetadatasection = lc$animation(file, resource);
        if (animationmetadatasection == null) return;
        Pair<Integer, Integer> pair = lc$frameSize(animationmetadatasection, pnginfo.width, pnginfo.height);
        LegacySpriteInfo1192 info = new LegacySpriteInfo1192(name, pair.getFirst(), pair.getSecond(), animationmetadatasection);
        queue.add(info);
    }

    /** 1.19.2 {@code getLoadedSprites}: the atlas's stitched sprites (a list mixins may change). */
    private List<TextureAtlasSprite> getLoadedSprites(ResourceManager resourceManager, Stitcher<?> stitcher, int mipLevel) {
        return lc$stitched;
    }

    @Unique
    private static Optional<Resource> lc$resource(@Nullable ResourceManager resourceManager, ResourceLocation file) {
        Resource found = LC$RESOURCE.get();
        if (found != null) return Optional.of(found);
        return resourceManager == null ? Optional.empty() : resourceManager.getResource(file);
    }

    @Unique
    @Nullable
    private static PngInfo1165 lc$png(ResourceLocation file, Resource resource) {
        try (InputStream inputstream = resource.open()) {
            return new PngInfo1165(file.toString(), inputstream);
        } catch (IOException ioexception) {
            LC$LOGGER.error("Using missing texture, unable to load {} : {}", file, ioexception);
            return null;
        }
    }

    @Unique
    @Nullable
    private static AnimationMetadataSection lc$animation(ResourceLocation file, Resource resource) {
        try {
            return resource.metadata().getSection(AnimationMetadataSection.SERIALIZER).orElse(AnimationMetadataSection.EMPTY);
        } catch (Exception exception) {
            LC$LOGGER.error("Unable to parse metadata from {} : {}", file, exception);
            return null;
        }
    }

    /** 1.19.2 {@code AnimationMetadataSection.getFrameSize(width, height)}: 1.19.3 answers a {@code FrameSize}. */
    @Unique
    private static Pair<Integer, Integer> lc$frameSize(AnimationMetadataSection section, int width, int height) {
        FrameSize size = section.calculateFrameSize(width, height);
        return Pair.of(size.width(), size.height());
    }
}
