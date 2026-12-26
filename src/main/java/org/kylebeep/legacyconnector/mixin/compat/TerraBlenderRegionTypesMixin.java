package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.level.dimension.DimensionType;
import org.kylebeep.legacyconnector.compat.terrablender.RegionTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import terrablender.api.RegionType;
import terrablender.api.SurfaceRuleManager;
import terrablender.worldgen.IExtendedNoiseGeneratorSettings;

/**
 * PACK COMPAT (TerraBlender 4, mod id "terrablender"; not legacy code): a dimension whose region type a mod added (made for TerraBlender 3) is prepared
 * like any other instead of stopping the server's start; see {@link RegionTypes}. Does nothing without TerraBlender or without such a type.
 */
@Pseudo
@Mixin(targets = "terrablender.util.LevelUtils", remap = false)
public abstract class TerraBlenderRegionTypesMixin {
    @Shadow(remap = false)
    public static RegionType getRegionTypeForDimension(Holder<DimensionType> dimension) {
        throw new AssertionError();
    }

    @WrapOperation(method = "initializeBiomes", at = @At(value = "INVOKE", target = "Lterrablender/api/RegionType;ordinal()I"), remap = false, require = 0)
    private static int legacyconnector$knownType(RegionType type, Operation<Integer> original) {
        return RegionTypes.added(type) ? RegionTypes.knownOrdinal(type) : original.call(type);
    }

    @WrapOperation(method = "initializeBiomes", at = @At(value = "INVOKE",
            target = "Lterrablender/worldgen/IExtendedNoiseGeneratorSettings;setRuleCategory(Lterrablender/api/SurfaceRuleManager$RuleCategory;)V"),
            remap = false, require = 0)
    private static void legacyconnector$categoryOfType(IExtendedNoiseGeneratorSettings settings, SurfaceRuleManager.RuleCategory chosen,
            Operation<Void> original, @Local(argsOnly = true) Holder<DimensionType> dimension) {
        RegionType type = getRegionTypeForDimension(dimension);
        original.call(settings, RegionTypes.category(type, chosen));
        RegionTypes.tell(settings, type);
    }
}
