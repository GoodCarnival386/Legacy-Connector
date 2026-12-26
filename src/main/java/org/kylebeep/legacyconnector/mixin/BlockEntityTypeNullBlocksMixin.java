package org.kylebeep.legacyconnector.mixin;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An old mod may make a block entity type with no set of blocks at all, and say in {@code isValid} which blocks it accepts. 1.21.1 reads the set itself
 * ({@code getValidBlocks}, asked by every capability registration), which throws on {@code null}.
 */
@Mixin(BlockEntityType.class)
public abstract class BlockEntityTypeNullBlocksMixin {
    @Shadow
    @Final
    @Mutable
    private Set<Block> validBlocks;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void legacyconnector$noBlocksIsEmpty(CallbackInfo ci) {
        if (validBlocks == null) validBlocks = Set.of();
    }
}
