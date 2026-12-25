package org.kylebeep.legacyconnector.v1_12_2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntitySignRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySign;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.kylebeep.legacyconnector.core.client.ReplacedSignRenderer;
import org.kylebeep.legacyconnector.v1_12_2.bridge.TileViews1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;

/** The game's signs through the renderer a 1.12.2 mod bound to {@link TileEntitySign}. */
final class SignRenderer1122 extends ReplacedSignRenderer {
    private static final Set<Class<?>> DRAWING = Set.of(TileEntitySpecialRenderer.class, TileEntitySignRenderer.class);

    @Override
    protected boolean bound() {
        var renderer = TileEntityRendererDispatcher.instance.getRenderer(TileEntitySign.class);
        return renderer != null && replaces(renderer.getClass(), DRAWING);
    }

    @Override
    protected void draw(SignBlockEntity sign, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var tile = TileViews1122.view(WorldBridge1122.wrap(sign.getLevel()), sign);
        if (tile != null) LegacyBlockEntityRenderer1122.renderTile(sign, tile, partialTick, pose, buffers, light, overlay);
    }
}
