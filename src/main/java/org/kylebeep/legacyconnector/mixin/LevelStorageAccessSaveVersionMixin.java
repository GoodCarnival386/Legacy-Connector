package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.kylebeep.legacyconnector.core.save.SaveVersion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The number of the layer's saved data ({@link SaveVersion}): looked at before any other part of the layer reads the world, and written into every {@code level.dat}. */
@Mixin(LevelStorageSource.LevelStorageAccess.class)
public abstract class LevelStorageAccessSaveVersionMixin {
    @Shadow
    @Final
    LevelStorageSource.LevelDirectory levelDirectory;

    @Shadow
    private void checkLock() {
        throw new AssertionError();
    }

    @Inject(method = "readAdditionalLevelSaveData", at = @At("HEAD"))
    private void legacyconnector$beforeRead(boolean fallback, CallbackInfo ci) {
        checkLock(); // as the game does next: a change that was cut short is finished only in a world that is ours
        SaveVersion.beforeRead(levelDirectory.path(), fallback);
    }

    @ModifyArg(method = "readAdditionalLevelSaveData", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/common/CommonHooks;readAdditionalLevelSaveData(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/world/level/storage/LevelStorageSource$LevelDirectory;)V"))
    private CompoundTag legacyconnector$todaysForm(CompoundTag root) {
        return SaveVersion.onLevelRead(root);
    }

    @Inject(method = "saveLevelData", at = @At("HEAD"))
    private void legacyconnector$saveNumber(CompoundTag tag, CallbackInfo ci) {
        SaveVersion.onLevelWrite(tag, levelDirectory.path());
    }
}
