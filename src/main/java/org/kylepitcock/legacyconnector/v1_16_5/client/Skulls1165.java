package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SkullBlock;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime;

/**
 * Skull types of Forge 1.16.5 mods. 1.16 drew a head through {@code SkullTileEntityRenderer}, which mods hooked for their own types (a mixin at the head of
 * its static render method); 1.17 split it into a model per type ({@code SkullBlockRenderer.createSkullRenderers}, NeoForge's {@code CreateSkullModels})
 * and a skin per type ({@code SKIN_BY_TYPE}), and every head on a mob, an armor stand or in the hand reads both: a type with neither crashed the renderer.
 * Forge 36 had no way to register them, so a 1.16.5 mod's own type gets the player head model and, unless the mod put one there, the default skin.
 */
public final class Skulls1165 {
    private Skulls1165() {}

    public static void createSkullModels(EntityRenderersEvent.CreateSkullModels event) {
        Set<SkullBlock.Type> done = new HashSet<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof AbstractSkullBlock skull)) continue;
            SkullBlock.Type type = skull.getType();
            if (type == null || type instanceof SkullBlock.Types || done.contains(type)) continue;
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!"1.16.5".equals(Forge1201Runtime.sourceVersion(id.getNamespace()))) continue;
            done.add(type);
            event.registerSkullModel(type, new SkullModel(event.getEntityModelSet().bakeLayer(ModelLayers.PLAYER_HEAD)));
            SkullBlockRenderer.SKIN_BY_TYPE.putIfAbsent(type, DefaultPlayerSkin.getDefaultTexture());
        }
    }
}
