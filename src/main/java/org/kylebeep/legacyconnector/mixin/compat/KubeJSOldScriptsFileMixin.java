package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.latvian.mods.kubejs.script.KubeJSContext;
import dev.latvian.mods.kubejs.script.ScriptFile;
import dev.latvian.mods.rhino.Scriptable;
import org.kylebeep.legacyconnector.compat.kubejs.old.OldScripts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** A script written for KubeJS 6 or before runs in the scope that has its names and calls ({@link OldScripts}); every other file as KubeJS runs it. */
@Pseudo
@Mixin(value = ScriptFile.class, remap = false)
public abstract class KubeJSOldScriptsFileMixin {
    @WrapOperation(method = "load", at = @At(value = "INVOKE",
            target = "Ldev/latvian/mods/kubejs/script/KubeJSContext;evaluateString(Ldev/latvian/mods/rhino/Scriptable;Ljava/lang/String;Ljava/lang/String;ILjava/lang/Object;)Ljava/lang/Object;"),
            remap = false, require = 0)
    private Object legacyconnector$oldScope(KubeJSContext cx, Scriptable scope, String source, String name, int line, Object security, Operation<Object> original) {
        return OldScripts.evaluate((ScriptFile) (Object) this, cx, scope, source, name, line, () -> original.call(cx, scope, source, name, line, security));
    }
}
