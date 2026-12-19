package org.kylepitcock.legacyconnector.mixin.compat;

import org.kylepitcock.legacyconnector.compat.kubejs.LegacyScriptTags;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * KubeJS 2001 (hosted 1.20.1 KubeJS): a script's source lines, once read, get their Forge tag literals in the converted data's spelling
 * ({@link LegacyScriptTags}; in memory only, the file is never written). Only while the hosted 1.20.1 KubeJS is loaded: a native KubeJS is never touched.
 */
@Pseudo
@Mixin(targets = "dev.latvian.mods.kubejs.script.ScriptFileInfo", remap = false)
public abstract class KubeJSLegacyScriptTagsMixin {
    @Shadow(remap = false)
    public String[] lines;

    @Shadow(remap = false)
    @Final
    public String location;

    @Inject(method = "preload", at = @At("TAIL"), remap = false)
    private void legacyconnector$translateForgeTags(CallbackInfo ci) {
        if (org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.modIds().contains("kubejs")) LegacyScriptTags.translate(location, lines);
    }
}
