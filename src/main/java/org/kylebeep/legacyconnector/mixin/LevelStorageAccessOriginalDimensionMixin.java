package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.nio.file.Path;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.kylebeep.legacyconnector.core.original.OriginalDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A mod's dimension of an original world is where the old game left it ({@link OriginalDimensions#folder}). */
@Mixin(LevelStorageSource.LevelStorageAccess.class)
public abstract class LevelStorageAccessOriginalDimensionMixin {
    @Shadow
    @org.spongepowered.asm.mixin.Final
    LevelStorageSource.LevelDirectory levelDirectory;

    @ModifyReturnValue(method = "getDimensionPath", at = @At("RETURN"))
    private Path legacyconnector$originalDimension(Path path, ResourceKey<Level> dimension) {
        return OriginalDimensions.folder(dimension, levelDirectory.path(), path);
    }
}
