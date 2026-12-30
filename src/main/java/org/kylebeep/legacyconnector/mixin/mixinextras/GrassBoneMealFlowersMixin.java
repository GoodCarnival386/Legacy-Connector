package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.kylebeep.legacyconnector.core.worldgen.LegacyFlowerFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Bone meal on grass takes the first flower feature of the biome. What an old mod added to one of the game's biomes ({@code BiomeGenBase.addFlower}) or to all
 * grass ({@code MinecraftForge.addGrassPlant}) would stand behind it and never be asked, and no data can put it in front.
 */
@Mixin(GrassBlock.class)
public abstract class GrassBoneMealFlowersMixin {
    @ModifyExpressionValue(method = "performBonemeal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/BiomeGenerationSettings;getFlowerFeatures()Ljava/util/List;"), require = 0)
    private List<ConfiguredFeature<?, ?>> legacyconnector$addedFlowers(List<ConfiguredFeature<?, ?>> flowers) {
        return LegacyFlowerFeature.withAdded(flowers);
    }
}
