package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import org.kylebeep.legacyconnector.core.WeatherStep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A legacy dimension with a weather step of its own runs that one instead of the game's ({@link WeatherStep}). */
@Mixin(ServerLevel.class)
public abstract class ServerLevelWeatherStepMixin implements WeatherStep.Stepper {
    @Shadow
    private void advanceWeatherCycle() {
        throw new AssertionError();
    }

    @Override
    public void legacyconnector$weatherStep() {
        advanceWeatherCycle();
    }

    @WrapOperation(method = "advanceWeatherCycle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;hasSkyLight()Z"))
    private boolean legacyconnector$ownStep(DimensionType type, Operation<Boolean> hasSkyLight) {
        return !WeatherStep.done((ServerLevel) (Object) this) && hasSkyLight.call(type);
    }
}
