package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylebeep.legacyconnector.core.SolidBoxes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A solid legacy entity is solid with the box its class answers ({@link SolidBoxes}). */
@Mixin(EntityGetter.class)
public interface EntityGetterSolidBoxesMixin {
    @Inject(method = "getEntityCollisions", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$ownBoxes(Entity mover, AABB region, CallbackInfoReturnable<List<VoxelShape>> cir) {
        List<VoxelShape> shapes = cir.getReturnValue();
        List<VoxelShape> own = SolidBoxes.own((EntityGetter) this, mover, region, shapes);
        if (own != shapes) cir.setReturnValue(own);
    }
}
