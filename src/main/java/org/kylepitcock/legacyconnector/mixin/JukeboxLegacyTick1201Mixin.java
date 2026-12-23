package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.Jukebox1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1's jukebox ticked on the instance ({@code tick(level, pos, state)}); 1.21.1's {@code tick} is static. Legacy hooks land in the method put back
 * here. Applied before mods' mixins (priority).
 */
@Mixin(value = JukeboxBlockEntity.class, priority = 100)
public abstract class JukeboxLegacyTick1201Mixin implements Jukebox1201.Ticked {
    @Override
    public void lc$tick(Level level, BlockPos pos, BlockState state) {
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private static void legacyconnector$ticked(Level level, BlockPos pos, BlockState state, JukeboxBlockEntity jukebox, CallbackInfo ci) {
        ((Jukebox1201.Ticked) jukebox).lc$tick(level, pos, state);
    }
}
