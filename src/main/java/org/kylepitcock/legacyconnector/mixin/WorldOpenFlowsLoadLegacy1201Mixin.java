package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ConnectionCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.19 to 1.20.1's private {@code WorldOpenFlows.doLoadLevel(lastScreen, levelId, safeMode, askForBackup)}, for mods that open a world without the
 * "experimental settings" question. 1.21.1 splits the opening into steps and always asks; the steps are the same, so a world opened this way takes them
 * and answers that one question with "continue". A new {@code WorldOpenFlows} is made for each world, so the mark needs no reset.
 */
@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsLoadLegacy1201Mixin implements ConnectionCompat.LegacyWorldOpener {
    @Unique
    private boolean legacyconnector$noBackupQuestion;

    @Shadow
    private LevelStorageSource.LevelStorageAccess createWorldAccess(String levelName) {
        throw new AssertionError();
    }

    @Shadow
    private void openWorldLoadLevelData(LevelStorageSource.LevelStorageAccess levelStorage, Runnable onFail) {
        throw new AssertionError();
    }

    /** What {@code openWorld} does, without its head, where the mods' own {@code loadLevel} hooks sit: they are the callers. */
    @Override
    public void legacyconnector$open(String levelId, boolean askForBackup, Runnable onFail) {
        this.legacyconnector$noBackupQuestion = !askForBackup;
        LevelStorageSource.LevelStorageAccess access = this.createWorldAccess(levelId);
        if (access != null) this.openWorldLoadLevelData(access, onFail);
    }

    @WrapOperation(method = "openWorldCheckWorldStemCompatibility", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/worldselection/WorldOpenFlows;askForBackup(Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;ZLjava/lang/Runnable;Ljava/lang/Runnable;)V"))
    private void legacyconnector$askForBackup(WorldOpenFlows self, LevelStorageSource.LevelStorageAccess levelStorage, boolean customized, Runnable loadLevel,
            Runnable onCancel, Operation<Void> original) {
        if (this.legacyconnector$noBackupQuestion) loadLevel.run();
        else original.call(self, levelStorage, customized, loadLevel, onCancel);
    }
}
