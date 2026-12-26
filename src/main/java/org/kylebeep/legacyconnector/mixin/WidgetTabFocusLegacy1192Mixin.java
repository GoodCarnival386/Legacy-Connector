package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import org.kylebeep.legacyconnector.v1_20_1.migrate.TabFocus1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A mod widget's own {@code changeFocus} says whether Tab stops at it, as up to 1.19.2. */
@Mixin(AbstractWidget.class)
public abstract class WidgetTabFocusLegacy1192Mixin {
    @Inject(method = "nextFocusPath", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$tab(FocusNavigationEvent event, CallbackInfoReturnable<ComponentPath> cir) {
        if (!(event instanceof FocusNavigationEvent.TabNavigation tab)) return;
        Boolean kept = TabFocus1201.asked(this, tab.forward());
        if (kept != null) cir.setReturnValue(kept ? ComponentPath.leaf((AbstractWidget) (Object) this) : null);
    }
}
