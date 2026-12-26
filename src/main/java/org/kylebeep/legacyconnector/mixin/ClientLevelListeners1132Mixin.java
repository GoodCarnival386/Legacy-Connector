package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_13_2.migrate.WorldListeners1132;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the client's level does, told to the world listeners of 1.13.2 mods ({@link WorldListeners1132}). Applied only with a 1.13.2 mod ({@code LegacyMixinPlugin}). */
@Mixin(ClientLevel.class)
public abstract class ClientLevelListeners1132Mixin {
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void legacyconnector$tellsBlockUpdate(BlockPos pos, BlockState oldState, BlockState newState, int flags, CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.blockChanged((Level) (Object) this, pos, oldState, newState, flags));
    }

    @Inject(method = "levelEvent(Lnet/minecraft/world/entity/player/Player;ILnet/minecraft/core/BlockPos;I)V", at = @At("HEAD"))
    private void legacyconnector$tellsEvent(Player player, int type, BlockPos pos, int data, CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.levelEvent(player, type, pos, data));
    }

    @Inject(method = "globalLevelEvent", at = @At("HEAD"))
    private void legacyconnector$tellsGlobalEvent(int id, BlockPos pos, int data, CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.globalLevelEvent(id, pos, data));
    }

    @Inject(method = "destroyBlockProgress", at = @At("HEAD"))
    private void legacyconnector$tellsBreakProgress(int breakerId, BlockPos pos, int progress, CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.destroyBlockProgress(breakerId, pos, progress));
    }

    @Inject(method = "playSeededSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V",
            at = @At("HEAD"))
    private void legacyconnector$tellsSound(Player player, double x, double y, double z, Holder<SoundEvent> sound, SoundSource category, float volume,
            float pitch, long seed, CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.func_184375_a(player, sound.value(), category, x, y, z, volume, pitch));
    }

    @Inject(method = "playSeededSound(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V",
            at = @At("HEAD"))
    private void legacyconnector$tellsEntitySound(Player player, Entity entity, Holder<SoundEvent> sound, SoundSource category, float volume, float pitch,
            long seed, CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.func_184375_a(player, sound.value(), category, entity.getX(), entity.getY(), entity.getZ(), volume, pitch));
    }

    @Inject(method = "setBlocksDirty", at = @At("HEAD"))
    private void legacyconnector$tellsDirty(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.setBlocksDirty(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ()));
    }

    @Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V", at = @At("HEAD"))
    private void legacyconnector$tellsParticle(ParticleOptions particle, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
            CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.addParticle(particle, particle.getType().getOverrideLimiter(), x, y, z, xSpeed, ySpeed, zSpeed));
    }

    @Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V", at = @At("HEAD"))
    private void legacyconnector$tellsForcedParticle(ParticleOptions particle, boolean force, double x, double y, double z, double xSpeed, double ySpeed,
            double zSpeed, CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.addParticle(particle, particle.getType().getOverrideLimiter() || force, x, y, z, xSpeed, ySpeed, zSpeed));
    }

    @Inject(method = "addAlwaysVisibleParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V", at = @At("HEAD"))
    private void legacyconnector$tellsVisibleParticle(ParticleOptions particle, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
            CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.addParticle(particle, false, true, x, y, z, xSpeed, ySpeed, zSpeed));
    }

    @Inject(method = "addAlwaysVisibleParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V", at = @At("HEAD"))
    private void legacyconnector$tellsForcedVisibleParticle(ParticleOptions particle, boolean force, double x, double y, double z, double xSpeed,
            double ySpeed, double zSpeed, CallbackInfo ci) {
        WorldListeners1132.tell(this, l -> l.addParticle(particle, particle.getType().getOverrideLimiter() || force, true, x, y, z, xSpeed, ySpeed, zSpeed));
    }
}
