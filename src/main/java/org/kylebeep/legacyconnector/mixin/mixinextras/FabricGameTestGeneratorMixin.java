package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.gametest.framework.GameTestRegistry;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A test generator of a Fabric mod may not stop the start. Fabric API calls every {@code fabric-gametest} entrypoint at the start; a generator of
 * an older library builds 1.20.1's {@code TestFunction} (another record in 1.21.1) and throws. The mod's tests are left out then.
 */
@Mixin(GameTestRegistry.class)
public abstract class FabricGameTestGeneratorMixin {
    @WrapOperation(method = "useTestGeneratorMethod", require = 0,
            at = @At(value = "INVOKE", target = "Ljava/lang/reflect/Method;invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;", remap = false))
    private static Object legacyconnector$leaveOutAFailingGenerator(Method method, Object instance, Object[] args, Operation<Object> original) {
        try {
            return original.call(method, instance, args);
        } catch (Exception | LinkageError e) {
            if (method.getDeclaringClass().getResource("/fabric.mod.json") == null) throw e;
            LoggerFactory.getLogger("Legacy Connector").warn("Legacy Connector: the game tests of {} are left out: {}",
                    method.getDeclaringClass().getName(), String.valueOf(e.getCause() == null ? e : e.getCause()));
            return List.of();
        }
    }
}
