package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.kylebeep.legacyconnector.core.original.OriginalPlayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Player files of a world the original game wrote keep their mods' stacks through the game's upgrade ({@link OriginalPlayers}). */
@Mixin(PlayerDataStorage.class)
public abstract class PlayerDataStorageOriginalWorldMixin {
    @ModifyExpressionValue(method = "load(Lnet/minecraft/world/entity/player/Player;Ljava/lang/String;)Ljava/util/Optional;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;readCompressed(Ljava/nio/file/Path;Lnet/minecraft/nbt/NbtAccounter;)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag legacyconnector$originalPlayer(CompoundTag player) {
        return OriginalPlayers.read(player);
    }
}
