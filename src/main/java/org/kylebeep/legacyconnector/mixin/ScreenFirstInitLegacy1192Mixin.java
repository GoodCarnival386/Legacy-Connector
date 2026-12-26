package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.kylebeep.legacyconnector.core.client.FirstInitClears;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A mod screen of up to 1.19.2 starts its first {@code init()} without widgets, as every later one ({@link FirstInitClears}). */
@Mixin(Screen.class)
public abstract class ScreenFirstInitLegacy1192Mixin {
    @Shadow
    @Final
    private List<GuiEventListener> children;

    @Shadow
    protected abstract void clearWidgets();

    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;init()V"), require = 0)
    private void legacyconnector$emptyBeforeTheFirstInit(Minecraft minecraft, int width, int height, CallbackInfo ci) {
        Screen self = (Screen) (Object) this;
        if (this.children.isEmpty() && self.renderables.isEmpty() || !FirstInitClears.of(this.getClass())) return;
        this.clearWidgets();
        self.setFocused(null);
    }
}
