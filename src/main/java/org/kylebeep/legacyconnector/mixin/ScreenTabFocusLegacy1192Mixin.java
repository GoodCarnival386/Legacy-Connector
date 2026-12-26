package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.kylebeep.legacyconnector.v1_20_1.migrate.TabFocus1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A mod screen's own {@code changeFocus} answers the Tab key, as up to 1.19.2: asked once, and once more (wrapping around) when it declined. */
@Mixin(Screen.class)
public abstract class ScreenTabFocusLegacy1192Mixin {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$tab(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (key != 258) return;
        boolean forward = !Screen.hasShiftDown();
        Boolean moved = TabFocus1201.asked(this, forward);
        if (moved == null) return;
        if (!moved) TabFocus1201.asked(this, forward);
        cir.setReturnValue(false);
    }
}
