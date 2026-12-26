package org.kylebeep.legacyconnector.mixin.compat;

import dev.latvian.mods.rhino.Context;
import org.kylebeep.legacyconnector.compat.kubejs.old.OldScripts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Item stacks as old scripts write them: {@code '3x a:b {nbt}'}, {@code {item: 'a:b', count: 3, nbt: {}}}. */
@Pseudo
@Mixin(targets = "dev.latvian.mods.kubejs.plugin.builtin.wrapper.ItemWrapper", remap = false)
public interface KubeJSOldScriptsItemsMixin {
    @ModifyVariable(method = {"wrapResult", "wrap"}, at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private static Object legacyconnector$oldForm(Object from, Context cx) {
        return OldScripts.item(cx, from);
    }
}
