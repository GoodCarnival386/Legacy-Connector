package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook sites (generic, {@code CoremodSites.Client.INVENTORY_ENTITY_SCALE}, {@code INVENTORY_ENTITY_X}): 1.7.10 coremods passed the size and x of
 * the entity drawn in the inventory (GuiInventory.drawEntityOnScreen) through hooks. 1.21's {@code renderEntityInInventoryFollowsAngle} draws it the same
 * way (position, scale, model translation, rotation). The scale hook gets the legacy scale before 1.21 divides it by the entity's own scale; the feet y
 * offered is where the model's feet are drawn. A no-op without such hooks. (A hook right after the scale, which moved the model by a height read from
 * the player's {@code yOffset}, has no place yet: the legacy player view keeps {@code yOffset} at 0, not 1.7.10's 1.62.)
 */
@CoremodHook
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenEntityHookMixin {
    @WrapOperation(method = "renderEntityInInventoryFollowsAngle", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;"
            + "renderEntityInInventory(Lnet/minecraft/client/gui/GuiGraphics;FFFLorg/joml/Vector3f;Lorg/joml/Quaternionf;Lorg/joml/Quaternionf;"
            + "Lnet/minecraft/world/entity/LivingEntity;)V"), require = 0)
    private static void legacyconnector$coremodInventoryEntity(GuiGraphics graphics, float x, float y, float scale, Vector3f translation, Quaternionf pose,
            Quaternionf camera, LivingEntity entity, Operation<Void> original, @Local(argsOnly = true, ordinal = 4) int legacyScale) {
        if (CoremodSites.Client.INVENTORY_ENTITY_SCALE.listed() || CoremodSites.Client.INVENTORY_ENTITY_X.listed()) {
            float feetY = y + translation.y * scale;
            if (CoremodSites.Client.INVENTORY_ENTITY_SCALE.listed()) scale = CoremodSites.Client.inventoryScale(entity, legacyScale) / entity.getScale();
            if (CoremodSites.Client.INVENTORY_ENTITY_X.listed()) x = CoremodSites.Client.inventoryX(entity, x, feetY);
        }
        original.call(graphics, x, y, scale, translation, pose, camera, entity);
    }
}
