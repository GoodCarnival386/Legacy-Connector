package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemModelShaper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.ItemOverride;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector4f;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyRecordItem;

/**
 * 1.16 members of the level, block and item renderers that 1.17 to 1.21 reshaped (round 10, session mc1165-render, the level part). Each answers what
 * the 1.16 member did, through the 1.21.1 member that replaced it; the call rows are in {@code forward/1.16.5/mc-calls.tsv} ("rendering round 10 level").
 */
public final class LevelRender1165 {
    private LevelRender1165() {}

    // ---- blocks and fluids drawn with 1.16 arguments (a java.util.Random, a boolean answer)

    /** 1.16 {@code BlockModelRenderer.renderModelFlat(..., rand, seed, overlay)} (Mojang: {@code tesselateWithoutAO}): flat lighting; 1.16 answered whether it drew. */
    public static boolean tesselateWithoutAO(ModelBlockRenderer renderer, BlockAndTintGetter level, BakedModel model, BlockState state, BlockPos pos,
            PoseStack pose, VertexConsumer consumer, boolean checkSides, Random random, long seed, int overlay) {
        renderer.tesselateWithoutAO(level, model, state, pos, pose, consumer, checkSides, RandomSource.create(seed), seed, overlay, ModelData.EMPTY, null);
        return true;
    }

    /** 1.16 {@code FluidBlockRenderer.render(level, pos, consumer, fluid)} (Mojang: {@code LiquidBlockRenderer.tesselate}): 1.19 added the block state. */
    public static boolean tesselateLiquid(LiquidBlockRenderer renderer, BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer, FluidState fluid) {
        renderer.tesselate(level, pos, consumer, level.getBlockState(pos), fluid);
        return true;
    }

}
