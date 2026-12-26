package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import org.kylebeep.legacyconnector.core.PackPictures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A texture file of a resource pack or mod jar that is not a PNG under its .png name. Up to 1.20.1 the bytes went straight to the image decoder, so a
 * JPEG saved as a texture loaded, and a mod could hook the decoder for a format of its own (Lib39's JPEG XL textures). 1.21.1 first insists on a PNG
 * header. {@link PackPictures} says for which reads the check is left out; the decoder refuses what it cannot read.
 */
@Mixin(NativeImage.class)
public class NativeImageOtherFormatsMixin {
    @WrapOperation(method = "read(Lcom/mojang/blaze3d/platform/NativeImage$Format;Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;read(Lcom/mojang/blaze3d/platform/NativeImage$Format;Ljava/nio/ByteBuffer;)Lcom/mojang/blaze3d/platform/NativeImage;"),
            require = 0)
    private static NativeImage legacyconnector$fromStream(NativeImage.Format format, ByteBuffer buffer, Operation<NativeImage> original,
            @Local(argsOnly = true) InputStream stream) throws IOException {
        return PackPictures.decoding(stream, () -> original.call(format, buffer));
    }

    @WrapOperation(method = "read(Lcom/mojang/blaze3d/platform/NativeImage$Format;Ljava/nio/ByteBuffer;)Lcom/mojang/blaze3d/platform/NativeImage;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/PngInfo;validateHeader(Ljava/nio/ByteBuffer;)V"), require = 0)
    private static void legacyconnector$otherFormats(ByteBuffer buffer, Operation<Void> original) {
        if (PackPictures.checkHeader(buffer)) original.call(buffer);
    }
}
