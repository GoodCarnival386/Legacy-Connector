package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_12_2.bridge.ArmorBridge1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The armour bar counts what worn 1.12.2 {@code ISpecialArmor} shows of itself, as Forge's {@code ForgeHooks.getTotalArmorValue} did. */
@Mixin(Gui.class)
public abstract class GuiSpecialArmor1122Mixin {
    @WrapOperation(method = "renderArmor", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getArmorValue()I"), require = 0)
    private static int legacyconnector$drawnArmor(Player player, Operation<Integer> armor) {
        return ArmorBridge1122.displayed(player, armor.call(player));
    }

    /** Whether the bar takes a row of its own. */
    @WrapOperation(method = "renderArmorLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getArmorValue()I"), require = 0)
    private int legacyconnector$armorRow(Player player, Operation<Integer> armor) {
        return ArmorBridge1122.displayed(player, armor.call(player));
    }
}
