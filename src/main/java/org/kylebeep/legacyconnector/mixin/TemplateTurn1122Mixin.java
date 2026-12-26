package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A structure the game places turns the tile entities of 1.12.2 mods after loading them, as 1.12.2's templates did. */
@Mixin(StructureTemplate.class)
public abstract class TemplateTurn1122Mixin {
    @WrapOperation(method = "placeInWorld", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V"))
    private void legacyconnector$turnTile(BlockEntity placed, CompoundTag tag, HolderLookup.Provider registries, Operation<Void> original, ServerLevelAccessor level,
            BlockPos offset, BlockPos pos, StructurePlaceSettings settings, RandomSource random, int flags) {
        original.call(placed, tag, registries);
        if (placed instanceof Legacy1122BlockEntity tile) tile.mcc$turned(settings.getMirror(), settings.getRotation());
    }
}
