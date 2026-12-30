package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import java.util.List;
import java.util.Set;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * A core shader's preprocessor puts each include file in once, and it remembers them for its whole life. The game processes one source with it; a mod that
 * compiles its changed source first and then lets the game compile one had the include files missing from the second. Each source starts afresh.
 */
@Mixin(targets = "net.minecraft.client.renderer.ShaderInstance$1")
public abstract class ShaderImportsAgainMixin extends GlslPreprocessor {
    @Shadow
    @Final
    private Set<String> importedPaths;

    @Override
    public List<String> process(String source) {
        importedPaths.clear();
        return super.process(source);
    }
}
