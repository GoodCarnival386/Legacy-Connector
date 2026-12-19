package org.kylepitcock.legacyconnector.mixin;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import org.kylepitcock.legacyconnector.v1_18_2.world.carver.Carvers1182;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A 1.18.2 carver that set its own {@code replaceableBlocks} carved those blocks; 1.19 reads them from the carver configuration, which the
 * carver's 1.18.2 configuration never named. For such a carver only (its set is in {@link Carvers1182}) the set answers; every other carver keeps
 * the configuration's.
 */
@Mixin(WorldCarver.class)
public abstract class WorldCarverReplaceableMixin {
    @Inject(method = "canReplaceBlock", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacyReplaceable(CarverConfiguration config, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        Set<Block> blocks = Carvers1182.replaceableOf((WorldCarver<?>) (Object) this);
        if (blocks != null) cir.setReturnValue(blocks.contains(state.getBlock()));
    }
}
