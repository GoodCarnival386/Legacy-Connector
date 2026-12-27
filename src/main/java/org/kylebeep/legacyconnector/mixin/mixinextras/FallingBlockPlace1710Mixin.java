package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.FallingBlockEntity;
import org.kylebeep.legacyconnector.core.FallingStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A falling block a 1.7.10 mod made is set down where the middle of its box is ({@link FallingStart#place}); any other as the game does it. */
@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockPlace1710Mixin {
    @ModifyExpressionValue(method = "tick()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/FallingBlockEntity;blockPosition()Lnet/minecraft/core/BlockPos;"), require = 0)
    private BlockPos legacyconnector$place(BlockPos own) {
        return FallingStart.place((FallingBlockEntity) (Object) this, own);
    }
}
