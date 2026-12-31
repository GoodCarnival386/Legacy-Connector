package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.DataResult;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.RegistryOps;
import org.kylebeep.legacyconnector.v1_7_10.bridge.NumberedTooltips;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An item's tooltip that names the item by its 1.7.10 number is read ({@link NumberedTooltips}); only one the game's own reader has refused. */
@Mixin(HoverEvent.ItemStackInfo.class)
public abstract class HoverItemByNumberMixin {
    @ModifyReturnValue(method = "legacyCreate", at = @At("RETURN"))
    private static DataResult<HoverEvent.ItemStackInfo> legacyconnector$byNumber(DataResult<HoverEvent.ItemStackInfo> read, Component text, RegistryOps<?> ops) {
        return read.isError() ? NumberedTooltips.read(read, text, ops) : read;
    }
}
