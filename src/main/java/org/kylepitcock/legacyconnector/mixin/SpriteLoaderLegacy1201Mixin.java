package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.textures.SpriteContentsConstructor;
import org.kylepitcock.legacyconnector.mixinplugin.LegacyMixinPlugin;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Puts back 1.20.1's {@code SpriteLoader.loadSprite(location, resource)} (mixin-targets.tsv E row), the static method that read one texture of an
 * atlas, for legacy mixins into it (a mod that reads its own texture metadata after the frame size is computed and builds the sprite itself). 1.21.1
 * reads sprites in the lambda of {@code SpriteResourceLoader.create}, which has no stable name and other locals. The copy has 1.20.1's locals in
 * their order (animation section, image, frame size from {@code calculateFrameSize}); the metadata sections the atlas asks for and NeoForge's sprite
 * constructor come from the atlas load that runs it.
 * <p>
 * Atlases read sprites through the copy only when a legacy mod's mixin was applied to the sprite loader ({@link LegacyMixinPlugin#LEGACY_SPRITE_LOADER});
 * otherwise 1.21.1's loader runs unchanged.
 */
@Mixin(value = SpriteLoader.class, priority = 100)
public abstract class SpriteLoaderLegacy1201Mixin {
    @Unique
    private static final boolean LC$LEGACY = Boolean.getBoolean(LegacyMixinPlugin.LEGACY_SPRITE_LOADER);
    @Unique
    private static final Logger LC$LOGGER = LogUtils.getLogger();

    /** The sprite being read on this thread: {metadata the atlas asks for (ResourceMetadata), the constructor it was given}. */
    @Unique
    private static final ThreadLocal<Object[]> LC$SPRITE = new ThreadLocal<>();

    @WrapOperation(method = "loadAndStitch(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/ResourceLocation;ILjava/util/concurrent/Executor;Ljava/util/Collection;)Ljava/util/concurrent/CompletableFuture;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/atlas/SpriteResourceLoader;create(Ljava/util/Collection;)Lnet/minecraft/client/renderer/texture/atlas/SpriteResourceLoader;"),
            require = 0)
    private SpriteResourceLoader lc$legacyLoader(Collection<MetadataSectionSerializer<?>> sections, Operation<SpriteResourceLoader> original) {
        if (!LC$LEGACY) return original.call(sections);
        return (location, resource, constructor) -> {
            ResourceMetadata metadata;
            try {
                metadata = resource.metadata().copySections(sections);
            } catch (Exception exception) {
                LC$LOGGER.error("Unable to parse metadata from {}", location, exception);
                return null;
            }
            Object[] outer = LC$SPRITE.get();
            LC$SPRITE.set(new Object[] {metadata, constructor});
            try {
                return loadSprite(location, resource);
            } finally {
                if (outer == null) LC$SPRITE.remove();
                else LC$SPRITE.set(outer);
            }
        };
    }

    /** 1.20.1 {@code loadSprite(location, resource)}: see the class comment. */
    @Nullable
    private static SpriteContents loadSprite(ResourceLocation location, Resource resource) {
        AnimationMetadataSection animationmetadatasection = lc$animation(location, resource);
        if (animationmetadatasection == null) return null;
        NativeImage nativeimage = lc$image(location, resource);
        if (nativeimage == null) return null;
        FrameSize framesize = animationmetadatasection.calculateFrameSize(nativeimage.getWidth(), nativeimage.getHeight());
        if (Mth.isMultipleOf(nativeimage.getWidth(), framesize.width()) && Mth.isMultipleOf(nativeimage.getHeight(), framesize.height()))
            return lc$create(location, framesize, nativeimage);
        LC$LOGGER.error("Image {} size {},{} is not multiple of frame size {},{}", location, nativeimage.getWidth(), nativeimage.getHeight(),
                framesize.width(), framesize.height());
        nativeimage.close();
        return null;
    }

    /** The sprite's metadata: the sections the atlas asks for, or the animation section alone (a legacy call outside an atlas load). */
    @Unique
    private static ResourceMetadata lc$metadata(Resource resource) throws IOException {
        Object[] sprite = LC$SPRITE.get();
        return sprite != null ? (ResourceMetadata) sprite[0] : resource.metadata().copySections(SpriteLoader.DEFAULT_METADATA_SECTIONS);
    }

    @Unique
    @Nullable
    private static AnimationMetadataSection lc$animation(ResourceLocation location, Resource resource) {
        try {
            return lc$metadata(resource).getSection(AnimationMetadataSection.SERIALIZER).orElse(AnimationMetadataSection.EMPTY);
        } catch (Exception exception) {
            LC$LOGGER.error("Unable to parse metadata from {}", location, exception);
            return null;
        }
    }

    @Unique
    @Nullable
    private static NativeImage lc$image(ResourceLocation location, Resource resource) {
        try (InputStream inputstream = resource.open()) {
            return NativeImage.read(inputstream);
        } catch (IOException ioexception) {
            LC$LOGGER.error("Using missing texture, unable to load {}", location, ioexception);
            return null;
        }
    }

    /** The sprite, made by the atlas load's constructor (NeoForge's custom sprite contents), as 1.21.1 makes it. */
    @Unique
    @Nullable
    private static SpriteContents lc$create(ResourceLocation location, FrameSize framesize, NativeImage nativeimage) {
        Object[] sprite = LC$SPRITE.get();
        try {
            ResourceMetadata metadata = sprite != null ? (ResourceMetadata) sprite[0] : ResourceMetadata.EMPTY;
            SpriteContentsConstructor constructor = sprite != null ? (SpriteContentsConstructor) sprite[1] : SpriteContents::new;
            return constructor.create(location, framesize, nativeimage, metadata);
        } catch (RuntimeException e) {
            nativeimage.close();
            throw e;
        }
    }
}
