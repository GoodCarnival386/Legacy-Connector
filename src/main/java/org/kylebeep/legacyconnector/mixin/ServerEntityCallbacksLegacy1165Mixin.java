package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_16_5.migrate.EntityRemoved1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** An entity leaves the level through the places 1.16.5 had for it, when a mod hooks one ({@link EntityRemoved1165}). */
@Mixin(targets = "net.minecraft.server.level.ServerLevel$EntityCallbacks")
public abstract class ServerEntityCallbacksLegacy1165Mixin {
    @Shadow
    @Final
    ServerLevel this$0;

    @WrapMethod(method = "onTrackingEnd(Lnet/minecraft/world/entity/Entity;)V")
    private void legacyconnector$leaves(Entity entity, Operation<Void> original) {
        ((EntityRemoved1165.Level) this.this$0).legacyconnector$leaves(entity, () -> original.call(entity));
    }
}
