package org.kylebeep.legacyconnector.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.v1_20_1.client.OptionsGrid1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A button an old mod pulled up beside Done stands there and not on the game's last row ({@link OptionsGrid1201}). */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenAddedButtonsMixin extends Screen {
    @Shadow @Final private static Component CREDITS_AND_ATTRIBUTION;
    @Shadow @Final private HeaderAndFooterLayout layout;

    private OptionsScreenAddedButtonsMixin(Component title) {
        super(title);
    }

    @Inject(method = "repositionElements", at = @At("TAIL"), require = 0)
    private void legacyconnector$besideDone(CallbackInfo ci) {
        // header, the grid in the order its buttons were added, footer
        List<AbstractWidget> all = new ArrayList<>();
        this.layout.visitWidgets(all::add);
        int last = -1;
        int done = -1;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getMessage().equals(CREDITS_AND_ATTRIBUTION)) last = i;
            if (all.get(i).getMessage().equals(CommonComponents.GUI_DONE)) done = i;
        }
        if (last < 0 || done < last + 2) return; // nothing was added after the game's last button
        List<int[]> own = new ArrayList<>();
        for (AbstractWidget b : all.subList(0, last + 1)) own.add(legacyconnector$box(b));
        for (AbstractWidget b : all.subList(last + 1, done)) {
            b.setY(OptionsGrid1201.y(legacyconnector$box(b), own, legacyconnector$box(all.get(done)), this.height));
        }
    }

    private static int[] legacyconnector$box(AbstractWidget b) {
        return new int[] {b.getX(), b.getY(), b.getWidth(), b.getHeight()};
    }
}
