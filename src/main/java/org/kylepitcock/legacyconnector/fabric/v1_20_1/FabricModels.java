package org.kylepitcock.legacyconnector.fabric.v1_20_1;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyModelResourceLocation;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ModelLocationCompat;

/**
 * Fabric API's model loading with 1.20.1's ids, where one {@code ResourceLocation} named a model file or, as its subclass, a block state or item.
 */
public final class FabricModels {
    private FabricModels() {}

    private static ResourceLocation id(ResourceLocation resource, ModelResourceLocation topLevel) {
        return topLevel == null ? resource : ModelLocationCompat.legacy(topLevel);
    }

    public static ResourceLocation id(ModelModifier.OnLoad.Context context) {
        return id(context.resourceId(), context.topLevelId());
    }

    public static ResourceLocation id(ModelModifier.BeforeBake.Context context) {
        return id(context.resourceId(), context.topLevelId());
    }

    public static ResourceLocation id(ModelModifier.AfterBake.Context context) {
        return id(context.resourceId(), context.topLevelId());
    }

    /** The model file of an id: {@code ns:thing#inventory} was {@code ns:item/thing}. */
    static ResourceLocation file(ResourceLocation id) {
        return id instanceof LegacyModelResourceLocation l && l.getVariant().equals("inventory")
                ? ResourceLocation.fromNamespaceAndPath(l.getNamespace(), "item/" + l.getPath()) : id;
    }

    public static void addModels(ModelLoadingPlugin.Context context, ResourceLocation[] ids) {
        addModels(context, Arrays.asList(ids));
    }

    public static void addModels(ModelLoadingPlugin.Context context, Collection<? extends ResourceLocation> ids) {
        context.addModels(ids.stream().map(FabricModels::file).toList());
    }

    static void extraModels(LegacyExtraModelProvider provider) {
        ModelLoadingPlugin.register(context ->
                provider.provideExtraModels(Minecraft.getInstance().getResourceManager(), id -> addModels(context, List.of(id))));
    }

    /** {@code ModelManager.getModel(id)} and {@code BakedModelManagerHelper.getModel(manager, id)}: an extra model of a mod, else what the game has by that id. */
    public static BakedModel getModel(ModelManager manager, LegacyModelResourceLocation id) {
        return getModel(manager, (ResourceLocation) id);
    }

    public static BakedModel getModel(ModelManager manager, ResourceLocation id) {
        BakedModel own = null;
        if (id instanceof LegacyModelResourceLocation l) {
            own = ModelLocationCompat.getModel(manager, l);
            if (own != null && own != manager.getMissingModel()) return own;
        }
        BakedModel extra = ((FabricBakedModelManager) manager).getModel(file(id));
        if (extra != null && extra != manager.getMissingModel()) return extra;
        return own != null ? own : ModelLocationCompat.getModel(manager, id);
    }
}
