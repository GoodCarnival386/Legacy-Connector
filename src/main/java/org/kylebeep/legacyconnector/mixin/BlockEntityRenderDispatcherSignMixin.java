package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.core.client.ReplacedSignRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A sign's renderer is the one a legacy mod bound to {@code TileEntitySign}, when there is one ({@link ReplacedSignRenderer}). */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherSignMixin {
    @ModifyReturnValue(method = "getRenderer", at = @At("RETURN"), require = 0)
    private <E extends BlockEntity> BlockEntityRenderer<E> legacyconnector$replacedSignRenderer(BlockEntityRenderer<E> modern, E blockEntity) {
        return ReplacedSignRenderer.of(blockEntity, modern);
    }
}
