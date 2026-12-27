package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.HostedMovingPiston;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A mod's own moving-piston tile entity ({@link HostedMovingPiston}, 1.7.10 and 1.12.2) moves its block itself: its tick is the mod's,
 * not the modern move, and the modern final tick (the moving block removed or replaced) leaves it alone, since the mod puts its block in place
 * itself and the removal is then its own doing.
 */
@Mixin(PistonMovingBlockEntity.class)
public abstract class PistonMovingLegacyTile1710Mixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$legacyTileTick(Level level, BlockPos pos, BlockState state, PistonMovingBlockEntity moving, CallbackInfo ci) {
        if (moving instanceof HostedMovingPiston legacy) {
            legacy.legacyTick(level);
            ci.cancel();
        }
    }

    @Inject(method = "finalTick", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyTileFinalTick(CallbackInfo ci) {
        if ((Object) this instanceof HostedMovingPiston) ci.cancel();
    }
}
