package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.kylebeep.legacyconnector.core.input.OptionKeyNames;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Two keys of one name must not get two lines of one name in options.txt: the next start would stop at them ({@link OptionKeyNames}). */
@Mixin(Options.class)
public abstract class OptionsKeyNamesMixin {
    @ModifyExpressionValue(method = "processOptionsForge", require = 0,
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keyMappings:[Lnet/minecraft/client/KeyMapping;", opcode = Opcodes.GETFIELD))
    private KeyMapping[] legacyconnector$ownNames(KeyMapping[] keys) {
        return OptionKeyNames.arrange(keys);
    }

    @WrapOperation(method = "processOptionsForge", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;getName()Ljava/lang/String;"))
    private String legacyconnector$savedName(KeyMapping key, Operation<String> name) {
        return OptionKeyNames.saved(key, name.call(key));
    }
}
