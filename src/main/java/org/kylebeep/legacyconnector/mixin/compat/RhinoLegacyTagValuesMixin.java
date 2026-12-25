package org.kylebeep.legacyconnector.mixin.compat;

import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.Scriptable;
import org.kylebeep.legacyconnector.compat.kubejs.LegacyScriptValues;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The numbers and strings of saved data as the KubeJS 6 scripts of hosted mods read them ({@link LegacyScriptValues}). */
@Pseudo
@Mixin(targets = {"dev.latvian.mods.rhino.NativeJavaMap", "dev.latvian.mods.rhino.NativeJavaList"}, remap = false)
public abstract class RhinoLegacyTagValuesMixin {
    @Inject(method = "get(Ldev/latvian/mods/rhino/Context;Ljava/lang/String;Ldev/latvian/mods/rhino/Scriptable;)Ljava/lang/Object;", at = @At("RETURN"),
            cancellable = true, remap = false, require = 0)
    private void legacyconnector$named(Context cx, String name, Scriptable start, CallbackInfoReturnable<Object> cir) {
        legacyconnector$plain(cx, cir);
    }

    @Inject(method = "get(Ldev/latvian/mods/rhino/Context;ILdev/latvian/mods/rhino/Scriptable;)Ljava/lang/Object;", at = @At("RETURN"),
            cancellable = true, remap = false, require = 0)
    private void legacyconnector$indexed(Context cx, int index, Scriptable start, CallbackInfoReturnable<Object> cir) {
        legacyconnector$plain(cx, cir);
    }

    private static void legacyconnector$plain(Context cx, CallbackInfoReturnable<Object> cir) {
        Object read = cir.getReturnValue();
        Object plain = LegacyScriptValues.read(cx, read);
        if (plain != read) cir.setReturnValue(plain);
    }
}
