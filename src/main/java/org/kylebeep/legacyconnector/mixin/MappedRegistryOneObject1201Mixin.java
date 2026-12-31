package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.resources.ResourceKey;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OneObjectPerEntry1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Entries read from data packs or sent by the server: a banner pattern and a painting is the same object in every world (see {@link OneObjectPerEntry1201}). */
@Mixin(MappedRegistry.class)
public abstract class MappedRegistryOneObject1201Mixin {
    @ModifyVariable(method = "register(ILnet/minecraft/resources/ResourceKey;Ljava/lang/Object;Lnet/minecraft/core/RegistrationInfo;)Lnet/minecraft/core/Holder$Reference;",
            at = @At("HEAD"), argsOnly = true)
    private Object legacyconnector$oneObjectPerEntry(Object value, int id, ResourceKey<?> key, Object same, RegistrationInfo info) {
        return key == null ? value : OneObjectPerEntry1201.of(key.location(), value);
    }
}
