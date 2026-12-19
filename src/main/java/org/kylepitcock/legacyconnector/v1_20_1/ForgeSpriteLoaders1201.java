package org.kylepitcock.legacyconnector.v1_20_1;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_20_1.net.minecraftforge.client.textures.ForgeTextureMetadata;
import legacyconnector.v1_20_1.net.minecraftforge.client.textures.ITextureAtlasSpriteLoader;
import legacyconnector.v1_20_1.net.minecraftforge.client.textures.TextureAtlasSpriteLoaderManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.neoforge.client.textures.SpriteContentsConstructor;
import org.kylepitcock.legacyconnector.core.problems.LegacyProblems;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyAtlasSprite1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacySpriteInfo1192;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.20.1's custom sprite loaders on NeoForge 1.21.1 (client only; hooked into {@code SpriteLoader} by {@code SpriteLoaderForgeLoader1201Mixin}).
 * Forge read the {@code forge} section of each texture's {@code .mcmeta} while an atlas loaded its sprites: a texture that names a registered loader got its
 * {@code SpriteContents} from {@code loader.loadContents(...)}, and when the atlas was stitched its sprite from {@code loader.makeSprite(...)}. Here the
 * atlas's resource loader is wrapped to do the first, and the stitched sprite map is passed through the second for the contents a legacy loader returned.
 * APPROXIMATION: Forge asked {@code makeSprite} of the loader named by the contents' own metadata; here it is the loader that made the contents (the same
 * loader whenever the mod passes the metadata it was given on, which is what loaders do). A loader that throws loses that texture (a plain sprite is loaded
 * instead) and is reported once.
 */
public final class ForgeSpriteLoaders1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/SpriteLoaders");
    /** Contents made by a legacy loader, and that loader (identity keys: SpriteContents does not override equals). */
    private static final Map<SpriteContents, ITextureAtlasSpriteLoader> MADE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Integer> MIP = ThreadLocal.withInitial(() -> 0);
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
    /** Contents of a Forge 1.19.2 loader's sprite, and that sprite (its {@code upload} writes the images). */
    private static final Map<SpriteContents, LegacyAtlasSprite1192> SPRITES_1192 = Collections.synchronizedMap(new WeakHashMap<>());

    private ForgeSpriteLoaders1201() {}

    /** The atlas's sprite resource loader, consulting legacy loaders for textures whose metadata names one; unchanged when no legacy loader exists. */
    public static SpriteResourceLoader wrap(SpriteResourceLoader base) {
        if (base == null || !TextureAtlasSpriteLoaderManager.mcc$any()) return base;
        return new SpriteResourceLoader() {
            @Override
            public SpriteContents loadSprite(ResourceLocation location, Resource resource, SpriteContentsConstructor constructor) {
                ForgeTextureMetadata forge = forgeMetadata(location, resource);
                ITextureAtlasSpriteLoader loader = forge.getLoader();
                if (loader == null) return base.loadSprite(location, resource, constructor);
                return base.loadSprite(location, resource, (id, frameSize, image, metadata) -> {
                    AnimationMetadataSection animation = metadata.getSection(AnimationMetadataSection.SERIALIZER).orElse(AnimationMetadataSection.EMPTY);
                    SpriteContents made;
                    try {
                        LegacyAtlasSprite1192 sprite1192 = loadWith1192(loader, id, Minecraft.getInstance().getResourceManager(), resource, frameSize, image,
                                animation);
                        if (sprite1192 != null) {
                            SpriteContents contents = constructor.create(id, frameSize, image, metadata);
                            if (contents != null) SPRITES_1192.put(contents, sprite1192);
                            return contents;
                        }
                        made = loader.loadContents(id, resource, frameSize, image, animation, forge);
                    } catch (RuntimeException | LinkageError e) {
                        failed(id, loader, e);
                        return constructor.create(id, frameSize, image, metadata);
                    }
                    if (made != null) MADE.put(made, loader);
                    return made;
                });
            }
        };
    }

    /**
     * A Forge 1.19.2 loader ({@code load(...)} built the sprite, a class of the mod on {@code LegacyAtlasSprite1192}): that sprite, or null for a 1.20.1
     * loader. The atlas, its size and the sprite's place in it are not known yet while sprites load: the loader gets no atlas, the frame size as the atlas
     * size and 0, 0 as the place (what a loader passes on to the sprite constructor, which keeps none of them). The texture's image stays the contents'
     * image; the sprite's {@code upload} writes it at each upload ({@link #uploading}).
     */
    static LegacyAtlasSprite1192 loadWith1192(ITextureAtlasSpriteLoader loader, ResourceLocation id, ResourceManager resources, Resource resource,
            FrameSize frameSize, NativeImage image, AnimationMetadataSection animation) {
        LegacySpriteInfo1192 info = new LegacySpriteInfo1192(id, frameSize.width(), frameSize.height(), animation);
        TextureAtlasSprite sprite = loader.load(null, resources, info, resource, frameSize.width(), frameSize.height(), 0, 0, 0, image);
        return sprite instanceof LegacyAtlasSprite1192 old ? old : null;
    }

    /**
     * The contents are uploaded to the atlas (the first frame, or a frame change of the animation): a 1.19.2 sprite's {@code upload} writes the images
     * first, as 1.19.2 called it at each upload ({@code frameX, frameY}: the frame's place in the image, as 1.19.2 passed it). A sprite that throws is
     * reported once and not asked again.
     */
    public static void uploading(SpriteContents contents, int frameX, int frameY, NativeImage[] images) {
        if (SPRITES_1192.isEmpty()) return;
        LegacyAtlasSprite1192 sprite = SPRITES_1192.get(contents);
        if (sprite == null) return;
        try {
            sprite.uploadImages(frameX, frameY, images);
        } catch (RuntimeException | LinkageError e) {
            SPRITES_1192.remove(contents);
            String key = sprite.getClass().getName();
            if (FAILED.add(key)) {
                LOG.error("Legacy sprite {} failed to write {} (logged once; the texture stays as it was)", key, contents.name(), e);
                LegacyProblems.record(LegacyProblems.Kind.RUNTIME_ERROR, contents.name().getNamespace(), "sprite " + key, e.toString());
            }
        }
    }

    private static ForgeTextureMetadata forgeMetadata(ResourceLocation location, Resource resource) {
        try {
            return ForgeTextureMetadata.forResource(resource);
        } catch (IOException | RuntimeException e) {
            return ForgeTextureMetadata.EMPTY;   // the vanilla loader reports an unreadable metadata file itself
        }
    }

    /** The mip level of the atlas being stitched (SpriteLoader.stitch, same thread as the sprite map). */
    public static void stitching(int mipLevel) {
        MIP.set(mipLevel);
    }

    /** Replaces the sprites whose contents a legacy loader made by that loader's {@code makeSprite}. */
    public static void makeSprites(ResourceLocation atlas, Map<ResourceLocation, TextureAtlasSprite> sprites, int atlasWidth, int atlasHeight) {
        if (sprites == null || MADE.isEmpty()) return;
        int mip = MIP.get();
        sprites.replaceAll((id, sprite) -> {
            ITextureAtlasSpriteLoader loader = MADE.get(sprite.contents());
            if (loader == null) return sprite;
            try {
                TextureAtlasSprite made = loader.makeSprite(atlas, sprite.contents(), atlasWidth, atlasHeight, sprite.getX(), sprite.getY(), mip);
                return made != null ? made : sprite;
            } catch (RuntimeException | LinkageError e) {
                failed(id, loader, e);
                return sprite;
            }
        });
    }

    private static void failed(ResourceLocation id, ITextureAtlasSpriteLoader loader, Throwable e) {
        String key = loader.getClass().getName();
        if (!FAILED.add(key)) return;
        LOG.error("Legacy sprite loader {} failed on {} (logged once; the texture loads as a plain sprite)", key, id, e);
        LegacyProblems.record(LegacyProblems.Kind.RUNTIME_ERROR, id.getNamespace(), "sprite loader " + key, e.toString());
    }
}
