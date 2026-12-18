package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.function.Function;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * The sprites of the model bake a legacy handler of {@code ModelEvent.ModifyBakingResult} runs in. Forge 36 (1.16) posted its model bake event after
 * the atlases were stitched and installed, so mods wrapping models there looked sprites up with {@code material.sprite()}; since 1.19.3 the event
 * comes before the model manager has its new atlases ("atlas is not initialized"). While such a handler runs, a 1.16 mod's {@code sprite()}
 * ({@code Models1165.sprite}) answers from the bake's own texture getter, the stitched atlases the baked models use.
 */
public final class BakeTextures {
    private static final ThreadLocal<Function<Material, TextureAtlasSprite>> CURRENT = new ThreadLocal<>();

    private BakeTextures() {}

    /** Runs a legacy handler of the bake event (LoadGuard1201 calls this with the event by class name, so common code never loads client classes). */
    public static void during(Object event, Runnable handler) {
        Function<Material, TextureAtlasSprite> previous = CURRENT.get();
        CURRENT.set(((ModelEvent.ModifyBakingResult) event).getTextureGetter());
        try {
            handler.run();
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }

    /** {@code material.sprite()}: the bake's sprite during a bake handler, the installed atlas's otherwise. */
    public static TextureAtlasSprite sprite(Material material) {
        Function<Material, TextureAtlasSprite> getter = CURRENT.get();
        return getter != null ? getter.apply(material) : material.sprite();
    }

    /** {@code minecraft.getTextureAtlas(atlas)}: during a bake handler, the bake's sprites of that atlas. */
    public static Function<net.minecraft.resources.ResourceLocation, TextureAtlasSprite> textureAtlas(net.minecraft.client.Minecraft minecraft,
            net.minecraft.resources.ResourceLocation atlas) {
        Function<Material, TextureAtlasSprite> getter = CURRENT.get();
        return getter != null ? texture -> getter.apply(new Material(atlas, texture)) : minecraft.getTextureAtlas(atlas);
    }
}
