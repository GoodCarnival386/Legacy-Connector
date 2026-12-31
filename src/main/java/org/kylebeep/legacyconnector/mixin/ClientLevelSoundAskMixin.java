package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import org.kylebeep.legacyconnector.core.EntitySounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A sound at a place is asked of old mods too, with the player it leaves out ({@link EntitySounds}). */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSoundAskMixin {
    @ModifyExpressionValue(method = "playSeededSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/EventHooks;onPlaySoundAtPosition(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FF)Lnet/neoforged/neoforge/event/PlayLevelSoundEvent$AtPosition;"))
    private PlayLevelSoundEvent.AtPosition legacyconnector$askOldMods(PlayLevelSoundEvent.AtPosition event, @Local(argsOnly = true) Player except) {
        return EntitySounds.ask(event, except);
    }
}
