package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity.TileEntitySignRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntitySign;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.kylebeep.legacyconnector.core.client.ReplacedSignRenderer;
import org.kylebeep.legacyconnector.v1_7_10.bridge.TileEntityBridge;

/** The game's signs through the renderer a 1.7.10 mod (or an older one hosted as such) bound to {@link TileEntitySign}. */
final class SignRenderer1710 extends ReplacedSignRenderer {
    private static final Set<Class<?>> DRAWING = Set.of(TileEntitySpecialRenderer.class, TileEntitySignRenderer.class);

    /** Asked from chunk meshing threads too; the class map is only read here, never filled. */
    @Override
    protected boolean bound() {
        return TileEntityRendererDispatcher.instance.mapSpecialRenderers.get(TileEntitySign.class) instanceof TileEntitySpecialRenderer renderer
                && replaces(renderer.getClass(), DRAWING);
    }

    @Override
    protected void draw(SignBlockEntity sign, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(TileEntityBridge.viewOf(sign) instanceof TileEntitySign tile)) return;
        tile.worldObj = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(sign.getLevel());
        tile.xCoord = sign.getBlockPos().getX();
        tile.yCoord = sign.getBlockPos().getY();
        tile.zCoord = sign.getBlockPos().getZ();
        LegacyBlockEntityRenderer.renderTile(sign, tile, partialTick, pose, buffers, light, overlay);
    }
}
