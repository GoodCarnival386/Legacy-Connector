package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.core.ChunkSaveMarks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A block entity that changes in a chunk on its way out is saved with it ({@link ChunkSaveMarks#changed}). */
@Mixin(Level.class)
public abstract class LevelChangedTileMixin {
    @ModifyExpressionValue(method = "blockEntityChanged", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;hasChunkAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean legacyconnector$changedOnItsWayOut(boolean there, BlockPos pos) {
        if (!there) ChunkSaveMarks.changed((Level) (Object) this, pos);
        return there;
    }
}
