package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OldList1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The scroll bar of a legacy mod's list stands where its version drew it, and its rows end there ({@link OldList1201}). */
@Mixin(AbstractSelectionList.class)
public abstract class SelectionListScrollbar1201Mixin extends AbstractWidget {
    private SelectionListScrollbar1201Mixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Shadow
    protected abstract int getScrollbarPosition();

    @ModifyReturnValue(method = "getScrollbarPosition", at = @At("RETURN"))
    private int legacyconnector$oldPlace(int x) {
        return OldList1201.old(getClass()) ? OldList1201.scrollbar(width) : x;
    }

    @ModifyReturnValue(method = "getEntryAtPosition", at = @At("RETURN"))
    private AbstractSelectionList.Entry<?> legacyconnector$leftOfTheBar(AbstractSelectionList.Entry<?> entry, double x, double y) {
        return entry != null && x >= getScrollbarPosition() && OldList1201.old(getClass()) ? null : entry;
    }
}
