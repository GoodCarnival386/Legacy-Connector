package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.PistonHeadRenderer;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import org.kylebeep.legacyconnector.core.client.MovingPistonDraw;
import org.kylebeep.legacyconnector.v1_12_2.bridge.LegacyMovingPiston1122;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyBlockEntityRenderer1122;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyMovingPiston1710;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyBlockEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A mod's own moving-piston tile entity (1.7.10 and 1.12.2) is drawn by the mod's tile entity renderer. A mod's own piston that takes its head back is drawn by
 * {@link MovingPistonDraw}: the game's drawing reads the facing and extended properties of its own piston block, which the mod's has not, and throws.
 */
@Mixin(PistonHeadRenderer.class)
public abstract class PistonHeadRendererLegacyTile1710Mixin {
    @Inject(method = "render(Lnet/minecraft/world/level/block/piston/PistonMovingBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyTileDrawn(PistonMovingBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay, CallbackInfo ci) {
        if (be instanceof LegacyMovingPiston1710 legacy) {
            LegacyBlockEntityRenderer.renderTile(be, legacy.legacy(), partialTick, pose, buffers, light, overlay);
            ci.cancel();
        } else if (be instanceof LegacyMovingPiston1122 legacy) {
            if (!LegacyBlockEntityRenderer1122.drawsMoving(be, legacy.legacy(), partialTick, pose, buffers, light, overlay)) {
                MovingPistonDraw.draw(be, MovingPistonDraw.Move.of(legacy.legacy(), partialTick), pose, buffers, overlay);
            }
            ci.cancel();
        } else if (be.isSourcePiston() && !be.isExtending() && MovingPistonDraw.isOldBase(be.getMovedState())) {
            MovingPistonDraw.draw(be, MovingPistonDraw.Move.of(be, partialTick), pose, buffers, overlay);
            ci.cancel();
        }
    }
}
