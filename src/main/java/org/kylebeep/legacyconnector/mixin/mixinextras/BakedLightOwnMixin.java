package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.nio.ByteBuffer;
import net.neoforged.neoforge.client.extensions.IVertexConsumerExtension;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import org.kylebeep.legacyconnector.v1_7_10.client.OwnLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A corner whose renderer set a light of its own is drawn with that alone ({@link OwnLight}). */
@Mixin(value = IVertexConsumerExtension.class, remap = false)
public interface BakedLightOwnMixin {
    @ModifyReturnValue(method = "applyBakedLighting(ILjava/nio/ByteBuffer;)I", at = @At("RETURN"), remap = false, require = 0)
    private int legacyconnector$ownLight(int light, int packedLight, ByteBuffer data) {
        int baked = data.getInt(IQuadTransformer.UV2 * 4);
        return OwnLight.is(baked) ? baked : light;
    }
}
