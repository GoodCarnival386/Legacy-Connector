package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.kylebeep.legacyconnector.v1_15_2.world.WorldTypes1152;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A new world of a dedicated server: {@code level-type} may name a legacy world type as its version did, by the bare name ({@link WorldTypes1152#levelType}). */
@Mixin(targets = "net.minecraft.server.dedicated.DedicatedServerProperties$WorldDimensionData")
public abstract class ServerLevelTypeNameMixin {
    @ModifyExpressionValue(method = "create", at = @At(value = "FIELD",
            target = "Lnet/minecraft/server/dedicated/DedicatedServerProperties$WorldDimensionData;levelType:Ljava/lang/String;"))
    private String legacyconnector$legacyLevelType(String name) {
        return WorldTypes1152.levelType(name);
    }
}
