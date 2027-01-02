package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyMobHost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A position message does not tell an old mob that walks itself whether it stands (see {@link LegacyMobHost#mcc$groundsItself}). */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerOldGroundMixin {
    @WrapWithCondition(method = {"handleMoveEntity", "handleTeleportEntity"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setOnGround(Z)V"), require = 0)
    private boolean legacyconnector$toldGround(Entity entity, boolean onGround) {
        return !(entity instanceof LegacyMobHost mob && mob.mcc$groundsItself());
    }
}
