package org.kylepitcock.legacyconnector.mixin;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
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
    public LegacySpriteInfo1192 legacyconnector$spriteInfo(ResourceLocation name, Resource resource) {
        Queue<LegacySpriteInfo1192> queue = new ConcurrentLinkedQueue<>();
        LC$RESOURCE.set(resource);
        try {
            lambda$getBasicSpriteInfos$2(name, null, queue);
        } finally {
            LC$RESOURCE.remove();
        }
        return queue.poll();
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
        ResourceLocation file = name.withPath(path -> "textures/" + path + ".png");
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
