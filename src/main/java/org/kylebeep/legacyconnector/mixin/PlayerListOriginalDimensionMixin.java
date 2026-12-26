package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.players.PlayerList;
import org.kylebeep.legacyconnector.core.original.OriginalDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player of an original world who stood in a mod's dimension is placed there again ({@link OriginalDimensions#apply}). */
@Mixin(PlayerList.class)
public abstract class PlayerListOriginalDimensionMixin {
    @ModifyReturnValue(method = "load", at = @At("RETURN"))
    private Optional<CompoundTag> legacyconnector$originalDimension(Optional<CompoundTag> player) {
        return player.map(OriginalDimensions::apply);
    }
}
