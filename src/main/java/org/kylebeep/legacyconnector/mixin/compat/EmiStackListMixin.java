package org.kylebeep.legacyconnector.mixin.compat;

import dev.emi.emi.api.stack.EmiStack;
import java.util.List;
import org.kylebeep.legacyconnector.compat.emi.EmiList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PACK COMPAT (EMI): old mods hide and show stacks in NEI's list while the game runs; EMI's plugins can only do it while EMI loads. */
@Pseudo
@Mixin(targets = "dev.emi.emi.registry.EmiStackList", remap = false)
public abstract class EmiStackListMixin {
    @Shadow(remap = false)
    public static List<EmiStack> filteredStacks;

    @Inject(method = "bakeFiltered", at = @At("TAIL"), remap = false, require = 0)
    private static void legacyconnector$hidden(CallbackInfo ci) {
        filteredStacks = EmiList.shown(filteredStacks);
    }
}
