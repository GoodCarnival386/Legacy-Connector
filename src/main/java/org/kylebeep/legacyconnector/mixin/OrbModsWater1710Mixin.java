package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.material.Fluid;
import org.kylebeep.legacyconnector.core.ModsWater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An experience orb fell through a 1.7.10 mod's water as through air (EntityXPOrb.onUpdate asks for lava only). */
@Mixin(ExperienceOrb.class)
public abstract class OrbModsWater1710Mixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ExperienceOrb;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean legacyconnector$sinks(ExperienceOrb orb, TagKey<Fluid> fluid, Operation<Boolean> original) {
        return original.call(orb, fluid) && !ModsWater.eyes(orb);
    }
}
