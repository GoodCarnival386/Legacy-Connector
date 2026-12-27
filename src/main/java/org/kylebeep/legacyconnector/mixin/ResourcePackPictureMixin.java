package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.io.InputStream;
import net.minecraft.server.packs.resources.Resource;
import org.kylebeep.legacyconnector.core.PackPictures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Remembers which streams come from a resource of a pack or mod jar ({@link PackPictures}); only the client decodes pictures. */
@Mixin(Resource.class)
public class ResourcePackPictureMixin {
    @ModifyReturnValue(method = "open", at = @At("RETURN"), require = 0)
    private InputStream legacyconnector$packStream(InputStream stream) {
        return PackPictures.opened(stream);
    }
}
