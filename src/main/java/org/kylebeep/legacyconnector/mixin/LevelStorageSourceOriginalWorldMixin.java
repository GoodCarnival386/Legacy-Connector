package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.kylebeep.legacyconnector.core.original.OriginalPlayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The single player of an original world is in {@code level.dat} ({@link OriginalPlayers#readLevel}), like that of a world a second version of a mod came to. */
@Mixin(LevelStorageSource.class)
public abstract class LevelStorageSourceOriginalWorldMixin {
    @ModifyExpressionValue(method = "readLevelDataTagFixed",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/LevelStorageSource;readLevelDataTagRaw(Ljava/nio/file/Path;)Lnet/minecraft/nbt/CompoundTag;"))
    private static CompoundTag legacyconnector$originalPlayer(CompoundTag root) {
        return org.kylebeep.legacyconnector.core.UnitWorlds.level(OriginalPlayers.readLevel(root));
    }
}
