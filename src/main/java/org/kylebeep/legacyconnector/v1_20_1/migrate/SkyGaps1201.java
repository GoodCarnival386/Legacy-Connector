package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;

/** 1.20.1 sky helpers of the game that mods call for a sky of their own. */
public final class SkyGaps1201 {
    private SkyGaps1201() {}

    /** 1.20.1's {@code LevelRenderer.buildSkyDisc} set the position shader before it built; 1.21.1's does not. */
    public static MeshData buildSkyDisc(CompatBufferBuilder builder, float y) {
        RenderSystem.setShader(GameRenderer::getPositionShader);
        return LevelRenderer.buildSkyDisc(CompatBufferBuilder.tesselatorOf(builder), y);
    }
}
