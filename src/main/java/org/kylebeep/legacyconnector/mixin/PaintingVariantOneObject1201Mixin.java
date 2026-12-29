package org.kylebeep.legacyconnector.mixin;

import com.mojang.serialization.Codec;
import net.minecraft.world.entity.decoration.PaintingVariant;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OneObjectPerEntry1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The codec the registry is read with, from data packs and from the server, gives one object per entry (see {@link OneObjectPerEntry1201}). */
@Mixin(PaintingVariant.class)
public abstract class PaintingVariantOneObject1201Mixin {
    @Shadow
    @Final
    @Mutable
    public static Codec<PaintingVariant> DIRECT_CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void legacyconnector$oneObjectPerEntry(CallbackInfo ci) {
        DIRECT_CODEC = OneObjectPerEntry1201.reading(DIRECT_CODEC);
    }
}
