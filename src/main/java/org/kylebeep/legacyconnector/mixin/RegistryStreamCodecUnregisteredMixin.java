package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.IdMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import org.kylebeep.legacyconnector.core.UnregisteredItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An item sent by its number, without a stack (its cooldown, its statistics, what a trade costs): one an old mod never registered is air ({@link UnregisteredItems}). */
@Mixin(targets = "net.minecraft.network.codec.ByteBufCodecs$25")
public abstract class RegistryStreamCodecUnregisteredMixin {
    @WrapOperation(method = "encode(Lnet/minecraft/network/RegistryFriendlyByteBuf;Ljava/lang/Object;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/IdMap;getIdOrThrow(Ljava/lang/Object;)I"), require = 0)
    private int legacyconnector$air(IdMap<?> map, Object entry, Operation<Integer> original) {
        return UnregisteredItems.lostEntry(entry) ? BuiltInRegistries.ITEM.getId(Items.AIR) : original.call(map, entry);
    }
}
