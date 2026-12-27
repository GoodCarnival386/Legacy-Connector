package legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.BlockModelShapes;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureMap;
import org.kylebeep.legacyconnector.v1_12_2.client.Models1122;

/** The baked models of the game, looked up by legacy location (see {@link Models1122#modernLocations}). */
public class ModelManager {
    private static final ModelManager INSTANCE = new ModelManager(TextureMap.mcc$blocks());
    private final TextureMap texMap;
    private final BlockModelShapes modelProvider = new BlockModelShapes(this);

    /** Phantom: the baked models by location (redirected to {@link #mcc$get$modelRegistry}). */
    @Deprecated
    public legacyconnector.v1_12_2.net.minecraft.util.registry.IRegistry<ModelResourceLocation, IBakedModel> modelRegistry;
    private org.kylebeep.legacyconnector.v1_12_2.client.BakedRegistry1122 mcc$registry;

    /** The game's models under their legacy locations; during ModelBakeEvent those being baked, as 1.12.2 set the field before it. Null before the first bake. */
    public static legacyconnector.v1_12_2.net.minecraft.util.registry.IRegistry<ModelResourceLocation, IBakedModel> mcc$get$modelRegistry(ModelManager m) {
        var models = org.kylebeep.legacyconnector.v1_12_2.client.CustomModels1122.baking();
        if (models == null) {
            var manager = net.minecraft.client.Minecraft.getInstance().getModelManager();
            models = manager == null ? null : manager.bakedRegistry;
        }
        if (models == null) return null;
        var registry = m.mcc$registry;
        if (registry == null || !registry.shows(models)) m.mcc$registry = registry = new org.kylebeep.legacyconnector.v1_12_2.client.BakedRegistry1122(models);
        return registry;
    }

    /**
     * The registry {@link #mcc$get$modelRegistry} hands out while ModelBakeEvent runs: the event's own, as in 1.12.2 (what a mod puts through either counts
     * for the steps after the event). Null when they are done.
     */
    public static void mcc$baking(org.kylebeep.legacyconnector.v1_12_2.client.BakedRegistry1122 registry) {
        INSTANCE.mcc$registry = registry;
    }

    /** The game keeps its own models; one is replaced by putting it into the registry. */
    public static void mcc$set$modelRegistry(ModelManager m,
            legacyconnector.v1_12_2.net.minecraft.util.registry.IRegistry<ModelResourceLocation, IBakedModel> value) {
    }

    public ModelManager(TextureMap textures) {
        texMap = textures;
    }

    public static ModelManager mcc$instance() {
        return INSTANCE;
    }

    public IBakedModel getModel(ModelResourceLocation modelLocation) {
        if (modelLocation == null) return getMissingModel();
        return Models1122.legacyModel(modelLocation);
    }

    public IBakedModel getMissingModel() {
        var manager = net.minecraft.client.Minecraft.getInstance().getModelManager();
        if (manager == null) return Models1122.unbaked();
        // during ModelBakeEvent the one being baked, on a resource reload too (Extra Utilities 2 compares the registry's models with it)
        var missing = Models1122.missingModern();
        return missing == null ? Models1122.unbaked() : Models1122.legacy(missing);
    }

    public TextureMap getTextureMap() {
        return texMap;
    }

    public BlockModelShapes getBlockModelShapes() {
        return modelProvider;
    }
}
