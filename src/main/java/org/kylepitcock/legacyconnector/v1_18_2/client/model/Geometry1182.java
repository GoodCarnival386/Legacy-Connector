package org.kylepitcock.legacyconnector.v1_18_2.client.model;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.SimpleModelState;
import net.neoforged.neoforge.client.model.geometry.BlockGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

/**
 * A Forge 1.18.2 {@link IModelGeometry1182} as a NeoForge {@link IUnbakedGeometry}. It is baked with no bakery (null); its bakery calls reach the baker of
 * the bake in progress ({@code v1_19_2.client.model.Bakery1192}, forward stage C rows).
 */
public final class Geometry1182 implements IUnbakedGeometry<Geometry1182> {
    private final IModelGeometry1182<?> legacy;

    Geometry1182(IModelGeometry1182<?> legacy) {
        this.legacy = legacy;
    }

    public IModelGeometry1182<?> legacy() {
        return legacy;
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState,
            ItemOverrides overrides) {
        return org.kylepitcock.legacyconnector.v1_19_2.client.model.Bakery1192.with(baker, () -> legacy.bake(new Configuration(context), null, spriteGetter, modelState, overrides, location(context)));
    }

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
        // Forge 1.18.2 resolved a geometry's parent models while collecting its textures (atlases list their textures themselves since 1.19.3)
        legacy.getTextures(new Configuration(context), modelGetter, new HashSet<>());
    }

    @Override
    public Set<String> getConfigurableComponentNames() {
        Set<String> names = new LinkedHashSet<>();
        for (IModelGeometryPart1182 part : legacy.getParts()) names.add(part.name());
        return names;
    }

    private static ResourceLocation location(IGeometryBakingContext context) {
        ResourceLocation id = ResourceLocation.tryParse(context.getModelName());
        return id != null ? id : ResourceLocation.fromNamespaceAndPath("legacyconnector", "unnamed_model");
    }

    /** Forge 1.18.2's {@code IModelConfiguration} over NeoForge's baking context. */
    static final class Configuration implements IModelConfiguration1182 {
        private final IGeometryBakingContext context;

        Configuration(IGeometryBakingContext context) {
            this.context = context;
        }

        @Override
        public UnbakedModel getOwnerModel() {
            return context instanceof BlockGeometryBakingContext block ? block.owner : null;
        }

        @Override
        public String getModelName() {
            return context.getModelName();
        }

        @Override
        public boolean isTexturePresent(String name) {
            return context.hasMaterial(name);
        }

        @Override
        public Material resolveTexture(String name) {
            return context.getMaterial(name);
        }

        @Override
        public boolean isShadedInGui() {
            return context.isGui3d();
        }

        @Override
        public boolean isSideLit() {
            return context.useBlockLight();
        }

        @Override
        public boolean useSmoothLighting() {
            return context.useAmbientOcclusion();
        }

        @Override
        public ItemTransforms getCameraTransforms() {
            return context.getTransforms();
        }

        @Override
        public ModelState getCombinedTransform() {
            return new SimpleModelState(context.getRootTransform());
        }

        @Override
        public boolean getPartVisibility(IModelGeometryPart1182 part, boolean fallback) {
            return context.isComponentVisible(part.name(), fallback);
        }
    }
}
