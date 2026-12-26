package org.kylebeep.legacyconnector.mixin.compat;

import forestry.api.apiculture.IBeeHousing;
import forestry.api.apiculture.genetics.IBee;
import forestry.api.apiculture.hives.IHiveFrame;
import forestry.api.core.genetics.capability.IIndividualHandlerItem;
import java.util.Collection;
import net.minecraft.util.Tuple;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.compat.forestry.housing.HostedFrames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PACK COMPAT (Forestry CE): the apiary's frame slots take, use and wear out the hive frames of legacy mods ({@link HostedFrames}). */
@Pseudo
@Mixin(targets = "forestry.apiculture.apiary.ApiaryInventory", remap = false)
public abstract class ApiaryHostedFramesMixin {
    /** {@code SLOT_FRAMES_1} and {@code SLOT_FRAMES_COUNT}. */
    private static final int legacyconnector$FIRST = 9, legacyconnector$END = 12;

    @Inject(method = "canSlotAccept", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$takesHostedFrame(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValueZ() || slot < legacyconnector$FIRST || slot >= legacyconnector$END) return;
        if (HostedFrames.of(stack) != null && ((Container) this).getItem(slot).isEmpty()) info.setReturnValue(true);
    }

    @Inject(method = "getFrames", at = @At("RETURN"), require = 0)
    private void legacyconnector$hostedFrames(CallbackInfoReturnable<Collection<Tuple<IHiveFrame, ItemStack>>> info) {
        for (int slot = legacyconnector$FIRST; slot < legacyconnector$END; slot++) {
            ItemStack stack = ((Container) this).getItem(slot);
            IHiveFrame frame = HostedFrames.of(stack);
            if (frame != null) info.getReturnValue().add(new Tuple<>(frame, stack.copy()));
        }
    }

    @Inject(method = "wearOutFrames", at = @At("TAIL"), require = 0)
    private void legacyconnector$wearsHostedFrames(IBeeHousing housing, int amount, CallbackInfo info) {
        Container self = (Container) this;
        for (int slot = legacyconnector$FIRST; slot < legacyconnector$END; slot++) {
            ItemStack stack = self.getItem(slot);
            IHiveFrame frame = HostedFrames.of(stack);
            if (frame != null && IIndividualHandlerItem.getIndividual(housing.getBeeInventory().getQueen()) instanceof IBee queen)
                self.setItem(slot, frame.frameUsed(housing, stack, queen, amount));
        }
    }
}
