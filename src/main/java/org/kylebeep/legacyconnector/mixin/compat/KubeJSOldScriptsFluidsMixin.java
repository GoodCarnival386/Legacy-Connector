package org.kylebeep.legacyconnector.mixin.compat;

import dev.latvian.mods.rhino.Context;
import org.kylebeep.legacyconnector.compat.kubejs.old.OldScripts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Fluids as old scripts write them: {@code {fluid: 'a:b', amount: 1000}}. */
@Pseudo
@Mixin(targets = "dev.latvian.mods.kubejs.fluid.FluidWrapper", remap = false)
public interface KubeJSOldScriptsFluidsMixin {
    @ModifyVariable(method = {"tryWrap", "wrap", "tryWrapIngredient", "wrapIngredient", "tryWrapSizedIngredient", "wrapSizedIngredient"}, at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private static Object legacyconnector$oldForm(Object from, Context cx) {
        return OldScripts.fluid(cx, from);
    }
}
