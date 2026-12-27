package org.kylebeep.legacyconnector.mixin;

import com.mojang.serialization.Dynamic;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.kylebeep.legacyconnector.client.WorldQuestionScreen;
import org.kylebeep.legacyconnector.core.WorldQuestion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@code level.dat} is read and nothing of the world is written yet: where FML asked about blocks and items no mod has any more. */
@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsMissingContentMixin {
    @Shadow
    private void openWorldCheckVersionCompatibility(LevelStorageSource.LevelStorageAccess levelStorage, LevelSummary levelSummary, Dynamic<?> levelData, Runnable onFail) {
        throw new AssertionError();
    }

    @Inject(method = "openWorldLoadLevelData", at = @At("HEAD"))
    private void legacyconnector$opening(LevelStorageSource.LevelStorageAccess levelStorage, Runnable onFail, CallbackInfo ci) {
        WorldQuestion.opening();
    }

    @Inject(method = "openWorldCheckVersionCompatibility", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$ask(LevelStorageSource.LevelStorageAccess levelStorage, LevelSummary levelSummary, Dynamic<?> levelData, Runnable onFail, CallbackInfo ci) {
        if (!levelSummary.isCompatible()) return; // it does not open anyway
        // NeoForge 21.1.228 and later has read it in openWorldLoadLevelData; 21.1.127 and 21.1.172 read it on a dedicated server only. A world restored from
        // level.dat_old was copied over level.dat before it came here again.
        if (WorldQuestion.unread()) levelStorage.readAdditionalLevelSaveData(false);
        WorldQuestion question = WorldQuestion.take();
        if (question == null) return;
        ci.cancel();
        WorldQuestionScreen.ask(question, levelStorage, () -> this.openWorldCheckVersionCompatibility(levelStorage, levelSummary, levelData, onFail), () -> {
            levelStorage.safeClose();
            WorldQuestion.closed();
            onFail.run();
        });
    }
}
