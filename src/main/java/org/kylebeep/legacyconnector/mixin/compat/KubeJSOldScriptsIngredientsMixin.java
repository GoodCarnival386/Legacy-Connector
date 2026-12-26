package org.kylebeep.legacyconnector.mixin.compat;

import dev.latvian.mods.rhino.Context;
import org.kylebeep.legacyconnector.compat.kubejs.old.OldScripts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Ingredients as old scripts write them: {@code '#forge:x'}, {@code {tag: 'forge:x'}}, stacks with NBT. */
@Pseudo
@Mixin(targets = "dev.latvian.mods.kubejs.plugin.builtin.wrapper.IngredientWrapper", remap = false)
public interface KubeJSOldScriptsIngredientsMixin {
    @ModifyVariable(method = {"wrapResult", "wrap"}, at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private static Object legacyconnector$oldForm(Object from, Context cx) {
        return OldScripts.ingredient(cx, from);
    }
}
