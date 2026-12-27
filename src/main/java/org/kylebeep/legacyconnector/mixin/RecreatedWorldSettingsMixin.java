package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelSummary;
import org.kylebeep.legacyconnector.core.client.WorldTypeEditors;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Re-Create" of the world list: the new world's screen starts with the settings the old world's type was given ({@link WorldTypeEditors}). */
@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.WorldSelectionList$WorldListEntry")
public abstract class RecreatedWorldSettingsMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    @Final
    LevelSummary summary;

    @Inject(method = "recreateWorld", at = @At("HEAD"))
    private void legacyconnector$settingsOfOldWorld(CallbackInfo ci) {
        WorldTypeEditors.recreating(this.minecraft.getLevelSource().getBaseDir().resolve(this.summary.getLevelId()));
    }

    @Inject(method = "recreateWorld", at = @At("RETURN"))
    private void legacyconnector$recreated(CallbackInfo ci) {
        WorldTypeEditors.recreating(null);
    }
}
