package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.kylepitcock.legacyconnector.v1_20_1.SideBySideRegistry1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A side-by-side library copy does not register entries in its native build's namespace ({@link SideBySideRegistry1201}). */
@Mixin(RegisterEvent.class)
public abstract class RegisterEventSideBySideMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/Registry;register(Lnet/minecraft/core/Registry;Lnet/minecraft/resources/ResourceLocation;Ljava/lang/Object;)Ljava/lang/Object;"),
            require = 0)
    private Object legacyconnector$sideBySideNamespace(Registry<Object> registry, ResourceLocation id, Object value, Operation<Object> original) {
        if (SideBySideRegistry1201.leaveOut(id)) return value;
        return original.call(registry, id, value);
    }
}
