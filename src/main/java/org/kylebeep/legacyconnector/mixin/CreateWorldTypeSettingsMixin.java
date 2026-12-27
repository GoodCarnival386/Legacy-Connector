package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.kylebeep.legacyconnector.core.client.WorldTypeEditors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The settings a mod's world type was given on the creation screen go with the new world ({@link WorldTypeEditors}). */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldTypeSettingsMixin {
    @Inject(method = "createNewWorld", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/worldselection/CreateWorldScreen;createNewWorldDirectory()Ljava/util/Optional;"))
    private void legacyconnector$worldTypeSettings(CallbackInfo ci) {
        WorldTypeEditors.creating((CreateWorldScreen) (Object) this);
    }
}
