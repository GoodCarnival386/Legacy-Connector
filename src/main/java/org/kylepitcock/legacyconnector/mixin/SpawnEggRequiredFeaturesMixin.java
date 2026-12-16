package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.SpawnEggItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.16.5 mods subclassed {@link SpawnEggItem} passing {@code null} as the {@link EntityType} to {@code super(null, ...)} and supplied the real type
 * lazily from {@code getType(CompoundTag)}. In 1.21.1, {@code SpawnEggItem.requiredFeatures()} dereferences {@code getDefaultType()} unconditionally
 * when creative tabs are built, crashing on opening the creative inventory.
 */
@Mixin(SpawnEggItem.class)
public abstract class SpawnEggRequiredFeaturesMixin {
    @Shadow
    public abstract EntityType<?> getDefaultType();

    @Inject(method = "requiredFeatures", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$nullDefaultTypeSafe(CallbackInfoReturnable<FeatureFlagSet> cir) {
        if (this.getDefaultType() == null) {
            cir.setReturnValue(FeatureFlagSet.of());
        }
    }
}
