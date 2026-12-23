package org.kylepitcock.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.profiling.ProfilerFiller;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ModelBakeryCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1's {@code ModelBakery.blockStateResources}: the block state files the bakery is made from, kept before it loads its first model
 * ({@link ModelBakeryCompat#blockStateResources}).
 */
@Mixin(ModelBakery.class)
public abstract class ModelBakeryBlockStates1201Mixin implements ModelBakeryCompat.BlockStateFiles {
    @Unique
    private Map<ResourceLocation, List<BlockStateModelLoader.LoadedJson>> legacyconnector$blockStateResources;

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V", ordinal = 0), require = 0)
    private void legacyconnector$keepBlockStateFiles(ProfilerFiller profiler, String section, Operation<Void> original,
            @Local(argsOnly = true, ordinal = 1) Map<ResourceLocation, List<BlockStateModelLoader.LoadedJson>> files) {
        this.legacyconnector$blockStateResources = files;
        original.call(profiler, section);
    }

    @Override
    public Map<ResourceLocation, List<BlockStateModelLoader.LoadedJson>> legacyconnector$blockStateResources() {
        return legacyconnector$blockStateResources;
    }
}
