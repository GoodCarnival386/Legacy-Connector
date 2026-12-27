package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.kylebeep.legacyconnector.core.input.OptionKeyNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Which keys hosted mods registered ({@link OptionKeyNames}). */
@Mixin(value = RegisterKeyMappingsEvent.class, remap = false)
public abstract class RegisterKeyMappingsHostedMixin {
    @Inject(method = "register", at = @At("HEAD"), require = 0)
    private void legacyconnector$hosted(KeyMapping key, CallbackInfo ci) {
        OptionKeyNames.registered(key);
    }
}
