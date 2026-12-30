package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.RunningGame;

/**
 * A blockstate variant no block owns, asked for by a mod as a part of its own model, is baked where its Forge {@code "transform"} puts it: one bar along
 * z at the block's lower west edge, moved to the other edges (a tank's frame). Forge baked the model with the variant's whole state.
 */
class MovedVariant1122Test {
    private static final String BAR = "{\"textures\": {\"all\": \"test:blocks/bar\"}, \"elements\": [{\"from\": [0, 0, 0], \"to\": [1, 1, 16], \"faces\": {"
            + "\"up\": {\"texture\": \"#all\"}, \"west\": {\"texture\": \"#all\", \"cullface\": \"west\"}}}]}";
    private static TextureAtlasSprite sprite;
    private RunningGame game;

    private static final class Sprite extends net.minecraft.client.renderer.texture.TextureAtlasSprite {
        Sprite() {
            super(TextureAtlas.LOCATION_BLOCKS, new SpriteContents(net.minecraft.resources.ResourceLocation.parse("test:block/bar"), new FrameSize(2, 2),
                    new com.mojang.blaze3d.platform.NativeImage(2, 2, true), net.minecraft.server.packs.resources.ResourceMetadata.EMPTY), 16, 16, 0, 0);
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        var modern = new Sprite();
        sprite = new TextureAtlasSprite("test:blocks/bar") {
            @Override
            public net.minecraft.client.renderer.texture.TextureAtlasSprite mcc$modern() {
                return modern;
            }
        };
    }

    @BeforeEach
    void open() throws ReflectiveOperationException {
        game = new RunningGame();
        var files = Map.of("test:models/block/moved_bar.json", BAR);
        var resources = new ReloadableResourceManager(PackType.CLIENT_RESOURCES);
        Allocated.set(resources, ReloadableResourceManager.class, "resources", Proxy.newProxyInstance(MovedVariant1122Test.class.getClassLoader(),
                new Class<?>[] {CloseableResourceManager.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("getResource")) return null;
                    String text = files.get(args[0].toString());
                    return text == null ? Optional.empty() : Optional.of(new Resource(null, () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8))));
                }));
        Allocated.set(game.minecraft, Minecraft.class, "resourceManager", resources);
    }

    @AfterEach
    void close() throws ReflectiveOperationException {
        game.close();
    }

    private static IBakedModel plain(String variant) {
        IBakedModel model = OrphanVariants1122.bakeNow(new ModelResourceLocation("test:moved_bar", variant), at -> sprite);
        assertNotNull(model, variant);
        return model;
    }

    private static IBakedModel retextured(String variant) {
        IBakedModel model = OrphanVariants1122.bakeRetextured(new ModelResourceLocation("test:moved_bar", variant), Map.of("all", "test:blocks/bar"), false, at -> sprite);
        assertNotNull(model, variant);
        return model;
    }

    /** The box the model's faces fill: least x, y, z, greatest x, y, z, in blocks. */
    private static float[] box(IBakedModel model) {
        float[] box = {9, 9, 9, -9, -9, -9};
        int quads = 0;
        for (int side = -1; side < 6; side++) {
            for (var quad : model.getQuads(null, side < 0 ? null : EnumFacing.byIndex(side), 0L)) {
                quads++;
                int[] data = quad.getVertexData();
                for (int vertex = 0; vertex < 4; vertex++) {
                    for (int axis = 0; axis < 3; axis++) {
                        float at = Float.intBitsToFloat(data[vertex * (data.length / 4) + axis]);
                        box[axis] = Math.min(box[axis], at);
                        box[axis + 3] = Math.max(box[axis + 3], at);
                    }
                }
            }
        }
        assertEquals(2, quads);
        return box;
    }

    private static void at(String variant, float... want) {
        assertArrayEquals(want, box(plain(variant)), 1.0E-4F, variant);
        assertArrayEquals(want, box(retextured(variant)), 1.0E-4F, variant + ", with textures of the mod's own");
    }

    private static final float THIN = 1 / 16F;

    @Test
    void aVariantThatNamesNoStateStaysWhereItIs() {
        at("plain", 0, 0, 0, THIN, THIN, 1);
    }

    @Test
    void aTranslationMovesTheModel() {
        at("east", 1, 0, 0, 1 + THIN, THIN, 1);
        at("top", 0, 1, 0, THIN, 1 + THIN, 1);
    }

    @Test
    void aTurnTurnsIt() {
        at("turned", 0, 0, 1 - THIN, 1, THIN, 1);
        at("quarter", 0, 0, 0, 1, THIN, THIN);
    }

    @Test
    void theViewsHoldOnlyWhatTheyName() {
        var gui = plain("top").handlePerspective(TransformType.GUI).getRight();
        assertEquals(0.5F, gui.m11, 1.0E-4F);
        assertEquals(0F, gui.m13, 1.0E-4F, "the model is up there already");
    }
}
