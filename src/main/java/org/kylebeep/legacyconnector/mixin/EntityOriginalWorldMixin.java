package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.core.original.OriginalPlayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The stand-ins in an original world's players, mobs, frames, chest minecarts and dropped items become the hosted stacks before the game reads them
 * ({@link OriginalPlayers#load}).
 */
@Mixin(Entity.class)
public abstract class EntityOriginalWorldMixin {
    @Inject(method = "load", at = @At("HEAD"))
    private void legacyconnector$originalStacks(CompoundTag tag, CallbackInfo ci) {
        OriginalPlayers.load(tag, ((Entity) (Object) this).registryAccess());
    }
}
