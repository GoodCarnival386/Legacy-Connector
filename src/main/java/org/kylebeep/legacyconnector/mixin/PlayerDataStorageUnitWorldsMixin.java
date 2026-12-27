package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.kylebeep.legacyconnector.core.UnitWorlds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Player files the start of a world could not change get the names of today as they are read, as chunks do ({@link UnitWorlds}). */
@Mixin(PlayerDataStorage.class)
public abstract class PlayerDataStorageUnitWorldsMixin {
    @ModifyReturnValue(method = "load(Lnet/minecraft/world/entity/player/Player;Ljava/lang/String;)Ljava/util/Optional;", at = @At("RETURN"))
    private Optional<CompoundTag> legacyconnector$names(Optional<CompoundTag> player) {
        return player.map(UnitWorlds::playerRead);
    }

    @ModifyExpressionValue(method = "save", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;saveWithoutId(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag legacyconnector$era(CompoundTag player) {
        return UnitWorlds.playerSaved(player);
    }
}
