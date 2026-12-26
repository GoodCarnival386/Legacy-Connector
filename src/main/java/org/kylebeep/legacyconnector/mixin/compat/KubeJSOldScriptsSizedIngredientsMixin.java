package org.kylebeep.legacyconnector.mixin.compat;

import dev.latvian.mods.rhino.Context;
import org.kylebeep.legacyconnector.compat.kubejs.old.OldScripts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Counted ingredients as old scripts write them: {@code '4x #forge:x'}. */
@Pseudo
@Mixin(targets = "dev.latvian.mods.kubejs.plugin.builtin.wrapper.SizedIngredientWrapper", remap = false)
public interface KubeJSOldScriptsSizedIngredientsMixin {
    @ModifyVariable(method = {"wrapResult", "wrap"}, at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private static Object legacyconnector$oldForm(Object from, Context cx) {
        return OldScripts.ingredient(cx, from);
    }
}
