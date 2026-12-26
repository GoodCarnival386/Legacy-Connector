package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Maps1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;

/** The wide frame around a 1.12.2 mod's map (its picture is drawn by {@code MapDrawing1122.inFrame}). */
@Mixin(ItemFrameRenderer.class)
public abstract class FramedLegacyMapMixin {
    // Not an @Expression: MixinExtras 0.4.1 (NeoForge 21.1.172 and older) does not know them, and the handler it left half made stopped the game.
    @WrapOperation(method = "getFrameModelResourceLoc", constant = @Constant(classValue = MapItem.class), require = 0)
    private boolean legacyconnector$mapFrame(Object item, Operation<Boolean> original, @Local(argsOnly = true) ItemStack stack) {
        return original.call(item) || Maps1122.mapItem(stack) != null;
    }
}
