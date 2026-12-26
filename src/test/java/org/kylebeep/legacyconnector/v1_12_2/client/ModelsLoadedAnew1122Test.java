package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat;
import legacyconnector.v1_12_2.net.minecraft.client.resources.IResourceManager;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ICustomModelLoader;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.IModel;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoaderRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A resource reload asks a mod's model loader again (Forge's ModelLoader cleared the registry's cache whenever it was made). */
class ModelsLoadedAnew1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Loader implements ICustomModelLoader {
        int loads;

        @Override
        public boolean accepts(ResourceLocation location) {
            return location.getNamespace().equals("anewtestmod");
        }

        @Override
        public IModel loadModel(ResourceLocation location) {
            loads++;
            return new IModel() {
                @Override
                public IBakedModel bake(IModelState state, VertexFormat format,
                        java.util.function.Function<ResourceLocation, legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite> textures) {
                    return null;
                }
            };
        }

        @Override
        public void onResourceManagerReload(IResourceManager manager) {}
    }

    @Test
    void theLoaderIsAskedOncePerLoad() throws Exception {
        var loader = new Loader();
        ModelLoaderRegistry.registerLoader(loader);
        var at = new ResourceLocation("anewtestmod", "block/machine");
        IModel first = ModelLoaderRegistry.getModel(at);
        assertSame(first, ModelLoaderRegistry.getModel(at));
        assertEquals(1, loader.loads);

        CustomModels1122.forgetLoaded();

        assertFalse(ModelLoaderRegistry.loaded(at));
        assertNotSame(first, ModelLoaderRegistry.getModel(at));
        assertEquals(2, loader.loads);
    }

    @Test
    void aModelFileAskedForStaysAskedFor() throws Exception {
        var file = new ResourceLocation("testmod", "block/asked_before_reload");
        ModelLoaderRegistry.getModel(file);
        CustomModels1122.forgetLoaded();
        assertTrue(ModelLoaderRegistry.mcc$requested().contains(file));
    }
}
