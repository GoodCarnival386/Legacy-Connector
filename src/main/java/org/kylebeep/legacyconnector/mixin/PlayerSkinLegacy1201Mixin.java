package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyListedPlayer1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPlayerSkin1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A 1.20.1 player class's own skin getters reach 1.21.1's {@code getSkin()} ({@link LegacyPlayerSkin1201}). */
@Mixin(AbstractClientPlayer.class)
public abstract class PlayerSkinLegacy1201Mixin implements LegacyListedPlayer1201 {
    @Shadow
    protected abstract PlayerInfo getPlayerInfo();

    @Override
    public boolean legacyconnector$listed() {
        return this.getPlayerInfo() != null;
    }

    @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
    private PlayerSkin legacyconnector$ownSkin(PlayerSkin game) {
        return LegacyPlayerSkin1201.apply(this, game);
    }
}
