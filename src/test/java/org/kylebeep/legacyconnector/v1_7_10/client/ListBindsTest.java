package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureManager;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A texture bound while a display list is compiled belongs to the list (a mod's overlay bound its picture there and was drawn with the block atlas). */
class ListBindsTest {
    private static final net.minecraft.resources.ResourceLocation OTHER = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("examplemod", "textures/other.png");

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void noBaking() {
        DisplayLists.setBake(false); // baking needs a graphics context
        RenderContext.bindTexture(OTHER);
    }

    @AfterEach
    void baking() {
        DisplayLists.setBake(true);
    }

    private static int list(int mode, Runnable body) {
        int id = DisplayLists.generate(1);
        DisplayLists.begin(id, mode);
        body.run();
        DisplayLists.end();
        return id;
    }

    private static String bound() {
        return RenderContext.texture().toString();
    }

    @Test
    void bindOf1710IsPartOfTheList() {
        int list = list(DisplayLists.GL_COMPILE, () -> TextureManager.INSTANCE.bindTexture(new ResourceLocation("examplemod:textures/overlay.png")));
        assertEquals(OTHER.toString(), bound(), "compiling binds nothing");
        DisplayLists.call(list);
        assertEquals("examplemod:textures/overlay.png", bound());
        RenderContext.bindTexture(OTHER);
        DisplayLists.call(list);
        assertEquals("examplemod:textures/overlay.png", bound(), "with every call");
    }

    @Test
    void compiledAndRunAtOnce() {
        int list = list(DisplayLists.GL_COMPILE_AND_EXECUTE, () -> TextureManager.INSTANCE.bindTexture(new ResourceLocation("examplemod:textures/overlay.png")));
        assertEquals("examplemod:textures/overlay.png", bound());
        RenderContext.bindTexture(OTHER);
        DisplayLists.call(list);
        assertEquals("examplemod:textures/overlay.png", bound());
    }

    @Test
    void bindOf1122IsLeftOutWhenTheTextureIsBoundAlready() {
        var textures = new legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureManager(null);
        var overlay = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("examplemod:textures/overlay.png");
        int list = list(DisplayLists.GL_COMPILE, () -> textures.bindTexture(overlay));
        assertEquals(OTHER.toString(), bound());
        DisplayLists.call(list);
        assertEquals("examplemod:textures/overlay.png", bound());
        // now it is the bound one: GlStateManager made no GL call, so the list draws with what is bound when it is called
        int same = list(DisplayLists.GL_COMPILE, () -> textures.bindTexture(overlay));
        RenderContext.bindTexture(OTHER);
        DisplayLists.call(same);
        assertEquals(OTHER.toString(), bound());
        // a texture bound in between was noted, so going back to the first one is kept
        textures.bindTexture(overlay);
        int back = list(DisplayLists.GL_COMPILE, () -> {
            textures.bindTexture(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("examplemod:textures/second.png"));
            textures.bindTexture(overlay);
        });
        RenderContext.bindTexture(OTHER);
        DisplayLists.call(back);
        assertEquals("examplemod:textures/overlay.png", bound());
    }

    @Test
    void lightmapCoordinatesArePartOfTheList() {
        RenderContext.setForcedLight(0);
        int list = list(DisplayLists.GL_COMPILE, () -> OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 160));
        assertEquals(0, RenderContext.vertexLight());
        assertEquals(240, OpenGlHelper.lastBrightnessX, "the field is set at once, as in the original");
        DisplayLists.call(list);
        assertEquals(240 | 160 << 16, RenderContext.vertexLight());
    }
}
