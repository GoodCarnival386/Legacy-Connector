package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.core.LevelTells;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A level is told where a sound is, not whose it is; 1.7.10's {@code PlaySoundAtEntityEvent} names the entity ({@link LevelTells}). */
@Mixin(Entity.class)
public abstract class EntitySpeaksMixin {
    @WrapOperation(method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
    private void legacyconnector$speaks(Level level, Player except, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, Operation<Void> play) {
        if (!LevelTells.heard()) play.call(level, except, x, y, z, sound, source, volume, pitch);
        else LevelTells.playing((Entity) (Object) this, null, () -> play.call(level, except, x, y, z, sound, source, volume, pitch));
    }
}
