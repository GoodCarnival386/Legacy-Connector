package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyArmorLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The first person arm of a player who wears a legacy chestplate has no sleeve: 1.7.10 skins had no outer layer (its {@code ModelBiped} has one box per
 * arm), so a suit's arm covers only the arm itself and the sleeve pokes through it. The third person view hides the layer in
 * {@link LegacyArmorLayer#registerOverlayHiding}; {@code renderHand} makes every part visible again before it draws the arm and then the sleeve.
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererLegacySleeveMixin {
    @WrapWithCondition(method = "renderHand", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"),
            require = 0)
    private boolean legacyconnector$sleeveUnderLegacyArmor(ModelPart sleeve, PoseStack pose, VertexConsumer consumer, int light, int overlay,
            @Local(argsOnly = true) AbstractClientPlayer player) {
        return !LegacyArmorLayer.hidesSleeves(player);
    }
}
