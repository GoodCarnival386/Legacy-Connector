package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.NetherPortalBlock;
import org.kylebeep.legacyconnector.v1_20_1.migrate.PortalWait1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The nether portal asks the entity's 1.20.1 {@code getPortalWaitTime()} ({@link PortalWait1201}) only where that answer differs from 1.21.1's own: a
 * legacy mod's override or mixin of it changed the wait. A 1.7.10 or 1.12.2 mod's entity is asked its {@code getMaxInPortalTime()}. Otherwise the result (other mods' changes included) is left as it is.
 */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalWaitMixin {
    @Inject(method = "getPortalTransitionTime", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$portalWaitTime(ServerLevel level, Entity entity, CallbackInfoReturnable<Integer> cir) {
        Integer old = org.kylebeep.legacyconnector.core.OldPortalWait.of(entity);
        if (old != null) {
            cir.setReturnValue(old);
            return;
        }
        int legacy = PortalWait1201.waitTime(entity);
        if (legacy != PortalWait1201.vanilla(entity, level)) cir.setReturnValue(legacy);
    }
}
