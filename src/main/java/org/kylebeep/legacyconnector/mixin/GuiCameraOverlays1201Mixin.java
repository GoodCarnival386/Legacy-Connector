package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import legacyconnector.v1_20_1.net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.kylebeep.legacyconnector.v1_20_1.client.OverlayEvents1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The parts of the camera layer that were overlays of their own in Forge 1.20.1: one a mod cancelled is not drawn, the others are ({@link OverlayEvents1201}). */
@Mixin(Gui.class)
public abstract class GuiCameraOverlays1201Mixin {
    @WrapOperation(method = "renderCameraOverlays", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;renderVignette(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/Entity;)V"), require = 0)
    private void legacyconnector$vignette(Gui self, GuiGraphics graphics, Entity camera, Operation<Void> original) {
        if (!OverlayEvents1201.cancelled(VanillaGuiOverlay.VIGNETTE)) original.call(self, graphics, camera);
    }

    @WrapOperation(method = "renderCameraOverlays", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;renderSpyglassOverlay(Lnet/minecraft/client/gui/GuiGraphics;F)V"), require = 0)
    private void legacyconnector$spyglass(Gui self, GuiGraphics graphics, float scale, Operation<Void> original) {
        if (!OverlayEvents1201.cancelled(VanillaGuiOverlay.SPYGLASS)) original.call(self, graphics, scale);
    }

    @WrapOperation(method = "renderCameraOverlays", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/Gui;renderTextureOverlay(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/resources/ResourceLocation;F)V"), require = 0)
    private void legacyconnector$pumpkin(Gui self, GuiGraphics graphics, ResourceLocation texture, float alpha, Operation<Void> original) {
        if (!OverlayEvents1201.cancelled(VanillaGuiOverlay.HELMET)) original.call(self, graphics, texture, alpha);
    }

    @WrapOperation(method = "renderCameraOverlays", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/extensions/common/IClientItemExtensions;renderHelmetOverlay(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"), require = 0)
    private void legacyconnector$helmet(IClientItemExtensions item, ItemStack stack, Player player, GuiGraphics graphics, DeltaTracker partialTick,
            Operation<Void> original) {
        if (!OverlayEvents1201.cancelled(VanillaGuiOverlay.HELMET)) original.call(item, stack, player, graphics, partialTick);
    }

    @WrapOperation(method = "renderCameraOverlays", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/Gui;renderTextureOverlay(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/resources/ResourceLocation;F)V"), require = 0)
    private void legacyconnector$frost(Gui self, GuiGraphics graphics, ResourceLocation texture, float alpha, Operation<Void> original) {
        if (!OverlayEvents1201.cancelled(VanillaGuiOverlay.FROSTBITE)) original.call(self, graphics, texture, alpha);
    }

    @WrapOperation(method = "renderCameraOverlays", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;renderPortalOverlay(Lnet/minecraft/client/gui/GuiGraphics;F)V"), require = 0)
    private void legacyconnector$portal(Gui self, GuiGraphics graphics, float alpha, Operation<Void> original) {
        if (!OverlayEvents1201.cancelled(VanillaGuiOverlay.PORTAL)) original.call(self, graphics, alpha);
    }
}
