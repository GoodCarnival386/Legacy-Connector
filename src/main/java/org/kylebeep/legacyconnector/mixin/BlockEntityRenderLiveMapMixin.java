package org.kylebeep.legacyconnector.mixin;

import java.util.Map;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.kylebeep.legacyconnector.client.LiveRenderers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A renderer that came after the reload is used at once, also where a performance mod answers from a copy of the map ({@link LiveRenderers}). */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderLiveMapMixin {
    @Shadow public Map<BlockEntityType<?>, BlockEntityRenderer<?>> renderers;

    @Inject(method = "getRenderer(Lnet/minecraft/world/level/block/entity/BlockEntity;)Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;",
            at = @At("HEAD"), cancellable = true)
    private void legacyconnector$live(BlockEntity blockEntity, CallbackInfoReturnable<BlockEntityRenderer<?>> cir) {
        BlockEntityRenderer<?> now = LiveRenderers.of(renderers, blockEntity.getType());
        if (now != null) cir.setReturnValue(now);
    }
}
