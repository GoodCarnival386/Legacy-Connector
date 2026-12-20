package org.kylepitcock.legacyconnector.mixin;

import java.util.List;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.fluids.FluidStack;
import org.kylepitcock.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.JeiCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * JEI 15's Forge {@code FluidHelper.getTooltip(ITooltipBuilder, FluidStack, TooltipFlag)} built a fluid ingredient's tooltip, and 1.20.1 mods hooked
 * its end to add their own lines (a fluid's temperature and state). JEI 19 builds it in {@code getTooltip(List, FluidStack, TooltipFlag)} (the class:
 * lib-classes.tsv). The old method is put back with an empty body for those hooks, and the new one calls it at its end with a builder that writes
 * into its list, only when a translated mixin hooks it ({@link LegacyHookTargets}). Applied before other mixins of the class (priority), so theirs see
 * the put-back. Nothing happens without JEI (pseudo target).
 */
@Pseudo
@Mixin(targets = "mezz.jei.neoforge.platform.FluidHelper", remap = false, priority = 500)
public abstract class JeiFluidHelperTooltipLegacy1201Mixin {
    @Unique
    private static final String LEGACY_TOOLTIP = "(Lmezz/jei/api/gui/builder/ITooltipBuilder;Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/minecraft/world/item/TooltipFlag;)V";

    @Unique
    private static byte legacyconnector$hooked;

    /** The JEI 15 method a legacy mixin hooks; its own body adds nothing (the list's lines come from JEI 19's method). */
    public void getTooltip(ITooltipBuilder tooltip, FluidStack stack, TooltipFlag flag) {}

    @Inject(method = "getTooltip(Ljava/util/List;Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/minecraft/world/item/TooltipFlag;)V", at = @At("TAIL"), require = 0)
    private void legacyconnector$legacyTooltip(List<Component> lines, FluidStack stack, TooltipFlag flag, CallbackInfo ci) {
        byte b = legacyconnector$hooked;
        if (b == 0) legacyconnector$hooked = b = LegacyHookTargets.hooked("mezz/jei/neoforge/platform/FluidHelper", "getTooltip", LEGACY_TOOLTIP) ? (byte) 2 : (byte) 1;
        if (b == 2) getTooltip((ITooltipBuilder) JeiCompat.tooltipBuilder(lines), stack, flag);
    }
}
