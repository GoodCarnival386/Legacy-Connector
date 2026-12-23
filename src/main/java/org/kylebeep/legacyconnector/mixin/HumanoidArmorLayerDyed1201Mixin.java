package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ArmorCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyDyeableLeatherItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Worn armour of an old mod that implements {@code DyeableLeatherItem}: up to 1.20.1 the armor layer drew it in the item's own {@code getColor(stack)} and then
 * its "overlay" texture in white. 1.21.1 tints only layers the material calls dyeable, for items in the {@code dyeable} tag, so it was drawn undyed.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerDyed1201Mixin {
    private static final String PIECE = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V";

    @Shadow
    private void renderModel(PoseStack pose, MultiBufferSource buffers, int light, Model model, int color, ResourceLocation texture) {
        throw new AssertionError();
    }

    @WrapOperation(method = PIECE, require = 0, at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/extensions/common/IClientItemExtensions;getArmorLayerTintColor(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ArmorMaterial$Layer;II)I"))
    private int legacyconnector$ownColor(IClientItemExtensions extensions, ItemStack stack, LivingEntity entity, ArmorMaterial.Layer layer, int index, int fallback,
            Operation<Integer> original) {
        if (index == 0 && stack.getItem() instanceof LegacyDyeableLeatherItem dyed) return 0xFF000000 | dyed.getColor(stack);
        return original.call(extensions, stack, entity, layer, index, fallback);
    }

    /** After the material's layers, before the trim. */
    @Inject(method = PIECE, require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private void legacyconnector$overlay(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, EquipmentSlot slot, int light, HumanoidModel<?> parts,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci,
            @Local ItemStack stack, @Local Model model, @Local boolean inner) {
        if (!(stack.getItem() instanceof LegacyDyeableLeatherItem) || !(stack.getItem() instanceof ArmorItem armor)) return;
        ArmorMaterial.Layer overlay = ArmorCompat.overlay(armor.getMaterial().value());
        if (overlay != null) this.renderModel(pose, buffers, light, model, -1, ClientHooks.getArmorTexture(entity, stack, overlay, inner, slot));
    }
}
