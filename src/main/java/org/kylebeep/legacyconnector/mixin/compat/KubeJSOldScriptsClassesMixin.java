package org.kylebeep.legacyconnector.mixin.compat;

import dev.latvian.mods.kubejs.script.KubeJSContext;
import org.kylebeep.legacyconnector.compat.kubejs.old.OldScripts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** {@code Java.loadClass('net.minecraftforge...')} of an old script finds the class under the name it has now. */
@Pseudo
@Mixin(value = KubeJSContext.class, remap = false)
public abstract class KubeJSOldScriptsClassesMixin {
    @ModifyVariable(method = "loadJavaClass(Ljava/lang/String;Z)Ldev/latvian/mods/rhino/NativeJavaClass;", at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private String legacyconnector$nameNow(String name) {
        return OldScripts.className((KubeJSContext) (Object) this, name);
    }
}
