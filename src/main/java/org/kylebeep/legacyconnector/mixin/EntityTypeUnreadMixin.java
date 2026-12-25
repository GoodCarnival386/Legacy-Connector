package org.kylebeep.legacyconnector.mixin;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.api.internal.InPlaceMods;
import org.kylebeep.legacyconnector.core.UnreadHosted;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The saved data of a translated mod's entity that throws while loading is kept by a marker in its place ({@link UnreadHosted}). */
@Mixin(EntityType.class)
public abstract class EntityTypeUnreadMixin {
    @Inject(method = "loadStaticEntity", at = @At("RETURN"), cancellable = true)
    private static void legacyconnector$keepWhatFailed(CompoundTag tag, Level level, CallbackInfoReturnable<Optional<Entity>> cir) {
        cir.setReturnValue(UnreadHosted.entity(cir.getReturnValue(), tag, level, InPlaceMods::isInPlaceNamespace));
    }
}
