package org.kylebeep.legacyconnector.v1_12_2.client;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.kylebeep.legacyconnector.v1_12_2.bridge.ItemBridge1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/** Resolve mesh definitions whose models are supplied dynamically during ModelBakeEvent. */
final class DynamicItemMeshes1122 {
    private static final ThreadLocal<java.util.Set<View>> RESOLVING = ThreadLocal.withInitial(
            () -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

    private DynamicItemMeshes1122() {}

    /** Mesh definitions first seen after a ModelBakeEvent: a later resource reload finds them registered already. */
    private static final java.util.Set<Object> FROM_BAKE = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    /** The mesh definitions that exist now; those added later were registered during the bake. */
    static java.util.Set<Object> registered() {
        java.util.Set<Object> out = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (var item : ItemBridge1122.modItems()) {
            var mesh = ModelLoader.mcc$mesh(item);
            if (mesh != null) out.add(mesh);
        }
        return out;
    }

    /** @param before the mesh definitions registered before ModelBakeEvent (the generated assets know only those) */
    static void wrap(Map<ModelResourceLocation, BakedModel> models, java.util.Set<Object> before, Map<String, BakedModel> putByName) {
        Map<String, BakedModel> named = new java.util.HashMap<>(putByName);
        for (var item : ItemBridge1122.modItems()) {
            var mesh = ModelLoader.mcc$mesh(item);
            // Variants declared with an earlier mesh already use the generated mesh-property model. Preserve that path. A mesh set in
            // ModelBakeEvent (IC2 registers its models, variants and meshes there) has only the models the event put.
            if (mesh == null) continue;
            java.util.Set<String> unregistered = null;
            if (before.contains(mesh) && !FROM_BAKE.contains(mesh) && !ModelLoader.mcc$variantList(item).isEmpty()) {
                // ... except for the locations the mesh returns that are no registered variant and that the mod put a model under in the
                // event (Botania's lexicon: the variants are the 2D books, the mesh returns lexicon_3d_default / lexicon_3d_elven, which
                // only its ModelBakeEvent fills with a model choosing the 2D book of that kind): the generated model cannot select those
                unregistered = putOutsideVariants(item, named);
                if (unregistered.isEmpty()) continue;
            } else if (!before.contains(mesh)) FROM_BAKE.add(mesh);
            for (var modern : ItemBridge1122.variants(item).values()) {
                if (modern == null) continue;
                var key = ModelResourceLocation.inventory(BuiltInRegistries.ITEM.getKey(modern));
                var base = models.get(key);
                if (base != null && !(base instanceof View)) models.put(key, new View(base, item, mesh, named, unregistered));
            }
        }
    }

    /** The names put in ModelBakeEvent under the item's namespace that are none of its registered variants. */
    private static java.util.Set<String> putOutsideVariants(legacyconnector.v1_12_2.net.minecraft.item.Item item, Map<String, BakedModel> named) {
        if (item.getRegistryName() == null) return java.util.Set.of();
        String prefix = item.getRegistryName().getNamespace() + ":";
        java.util.Set<String> variants = new java.util.HashSet<>();
        for (var v : ModelLoader.mcc$variantList(item)) {
            variants.add(v instanceof legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation m ? m.toString()
                    : new legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation(v, "inventory").toString());
        }
        java.util.Set<String> out = new java.util.HashSet<>();
        for (String name : named.keySet()) {
            if (name.startsWith(prefix) && !variants.contains(name)) out.add(name);
        }
        return out;
    }

    /**
     * The item form of a fluid's model: one flat quad of the still texture in the fluid's colour, posed by the variant's transform.
     *
     * @param merged the variant the location names
     * @param ownColours whether the mod gave the item a colour handler: Forge lays that one over the quad. The layer's own handler
     *        ({@link Fluids1122}) answers the colour of one fluid, which is already in the corners here.
     */
    static java.util.Optional<BakedModel> fluidItem(String name, com.google.gson.JsonObject merged, boolean ownColours) {
        var fluid = legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry.getFluid(name);
        if (fluid == null) return java.util.Optional.empty();
        var model = new legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelFluid(fluid);
        var state = merged == null ? model.getDefaultState() : CustomModels1122.variantState(model, merged);
        return java.util.Optional.of(Models1122.modern(model.mcc$bake(state,
                legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats.ITEM, ModelLoader.defaultTextureGetter(), ownColours ? 0 : -1)));
    }

    private static final class View extends BakedModelWrapper<BakedModel> {
        private final legacyconnector.v1_12_2.net.minecraft.item.Item item;
        private final legacyconnector.v1_12_2.net.minecraft.client.renderer.ItemMeshDefinition mesh;
        private final ItemOverrides overrides = new ItemOverrides() {
            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
                var resolving = RESOLVING.get();
                // A legacy mesh (or another model's override) can route back to this model.
                if (!resolving.add(View.this)) return originalModel;
                try {
                    var legacy = Stacks1122.fromModern(stack);
                    var location = ModelLoader.mcc$location(legacy, mesh);
                    String fluid = location == null || named.containsKey(location.toString()) ? null : fluidOf(location);
                    if (fluid != null) {
                        // a fluid's block state (Thermal Foundation's fluid#cryotheum) is drawn by the fluid renderer, its model has no faces
                        if (location.equals(ModelLoader.mcc$model(legacy.getItem(), legacy.getMetadata()))) return originalModel;
                        var other = fluids.computeIfAbsent(location.toString(), k -> fluidItem(fluid,
                                org.kylebeep.legacyconnector.v1_12_2.Assets1122.variantAlt(location), Colors1122.items().mcc$handlers().containsKey(item)));
                        if (other.isPresent()) return other.get();
                    } else if (location != null) {
                        var manager = Minecraft.getInstance().getModelManager();
                        var selected = select(location);
                        if (selected != null && selected != manager.getMissingModel() && selected != View.this && selected != originalModel) {
                            return selected.getOverrides().resolve(selected, stack, level, entity, seed);
                        }
                    }
                    return originalModel.getOverrides().resolve(originalModel, stack, level, entity, seed);
                } catch (RuntimeException | LinkageError e) {
                    RenderErrors1122.report("resolving a legacy item mesh", e);
                    return originalModel;
                } finally {
                    resolving.remove(View.this);
                    if (resolving.isEmpty()) RESOLVING.remove();
                }
            }
        };

        private final Map<String, BakedModel> named;
        /** The fluid of each location the mesh returned, "" for none: read from the blockstate file once. */
        private final Map<String, String> fluidNames = new java.util.concurrent.ConcurrentHashMap<>();
        private final Map<String, java.util.Optional<BakedModel>> fluids = new java.util.concurrent.ConcurrentHashMap<>();
        /** Null: any location. Else the only locations this view selects (put in the event, no registered variant); the generated model does the rest. */
        private final java.util.Set<String> only;

        View(BakedModel base, legacyconnector.v1_12_2.net.minecraft.item.Item item, legacyconnector.v1_12_2.net.minecraft.client.renderer.ItemMeshDefinition mesh, Map<String, BakedModel> named,
                java.util.Set<String> only) {
            super(base);
            this.item = item;
            this.mesh = mesh;
            this.named = named;
            this.only = only;
        }

        /**
         * The model a legacy location names: the one the mod put under it, else the modern location it stands for (a block state's
         * variant name, which a mesh of block items returns, is a {@code meta=N} state now).
         */
        private BakedModel select(legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation location) {
            BakedModel put = named.get(location.toString());
            if (only != null) return only.contains(location.toString()) ? put : null;
            if (put != null) return put;
            var manager = Minecraft.getInstance().getModelManager();
            var direct = manager.getModel(new ModelResourceLocation(location.mcc$modern(), location.getVariant()));
            if (direct != null && direct != manager.getMissingModel()) return direct;
            for (var modern : Models1122.modernLocations(location)) {
                var model = manager.getModel(modern);
                if (model != null && model != manager.getMissingModel()) return model;
            }
            return null;
        }

        private String fluidOf(legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation location) {
            String name = fluidNames.computeIfAbsent(location.toString(), k -> {
                String fluid = org.kylebeep.legacyconnector.v1_12_2.Assets1122.fluidOfItemLocation(location);
                return fluid == null ? "" : fluid;
            });
            return name.isEmpty() ? null : name;
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
    }
}
