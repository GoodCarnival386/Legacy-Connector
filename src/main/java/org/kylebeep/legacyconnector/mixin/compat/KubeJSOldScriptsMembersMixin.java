package org.kylebeep.legacyconnector.mixin.compat;

import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.NativeJavaObject;
import dev.latvian.mods.rhino.Scriptable;
import org.kylebeep.legacyconnector.compat.kubejs.old.OldScripts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Members of Java objects that old scripts call and the objects no longer have ({@link OldScripts}); nothing changes for the other scripts. */
@Pseudo
@Mixin(value = NativeJavaObject.class, remap = false)
public abstract class KubeJSOldScriptsMembersMixin {
    @Inject(method = "get(Ldev/latvian/mods/rhino/Context;Ljava/lang/String;Ldev/latvian/mods/rhino/Scriptable;)Ljava/lang/Object;", at = @At("HEAD"),
            cancellable = true, remap = false, require = 0)
    private void legacyconnector$replaced(Context cx, String name, Scriptable start, CallbackInfoReturnable<Object> cir) {
        if (!OldScripts.active()) return;
        Object value = OldScripts.replaced((NativeJavaObject) (Object) this, cx, name);
        if (value != null) cir.setReturnValue(value);
    }

    @Inject(method = "get(Ldev/latvian/mods/rhino/Context;Ljava/lang/String;Ldev/latvian/mods/rhino/Scriptable;)Ljava/lang/Object;", at = @At("RETURN"),
            cancellable = true, remap = false, require = 0)
    private void legacyconnector$missing(Context cx, String name, Scriptable start, CallbackInfoReturnable<Object> cir) {
        if (!OldScripts.active() || cir.getReturnValue() != Scriptable.NOT_FOUND) return;
        Object value = OldScripts.missing((NativeJavaObject) (Object) this, cx, name);
        if (value != null) cir.setReturnValue(value);
    }

    @Inject(method = "put(Ldev/latvian/mods/rhino/Context;Ljava/lang/String;Ldev/latvian/mods/rhino/Scriptable;Ljava/lang/Object;)V", at = @At("HEAD"),
            cancellable = true, remap = false, require = 0)
    private void legacyconnector$oldSetter(Context cx, String name, Scriptable start, Object value, CallbackInfo ci) {
        if (OldScripts.active() && OldScripts.put((NativeJavaObject) (Object) this, cx, name, value)) ci.cancel();
    }
}
