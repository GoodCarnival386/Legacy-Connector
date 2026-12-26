package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.ByteBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A texture file that is not a PNG under its .png name. Up to 1.20.1 the bytes went straight to the image decoder, so a JPEG saved as a texture loaded,
 * and a mod could hook the decoder for a format of its own (Lib39's JPEG XL textures). 1.21.1 first insists on a PNG header. Files that start as a PNG
 * are still checked; the others reach the decoder, which refuses what it cannot read.
 */
@Mixin(NativeImage.class)
public class NativeImageOtherFormatsMixin {
    @WrapOperation(method = "read(Lcom/mojang/blaze3d/platform/NativeImage$Format;Ljava/nio/ByteBuffer;)Lcom/mojang/blaze3d/platform/NativeImage;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/PngInfo;validateHeader(Ljava/nio/ByteBuffer;)V"), require = 0)
    private static void legacyconnector$otherFormats(ByteBuffer buffer, Operation<Void> original) {
        int at = buffer.position();
        boolean png = buffer.remaining() >= 4 && buffer.getInt(at) == (buffer.order() == java.nio.ByteOrder.BIG_ENDIAN ? 0x89504E47 : 0x474E5089);
        if (png) original.call(buffer);
    }
}
