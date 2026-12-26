package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

/**
 * The {@code Operation} a wrap handler written with the layer's types gets ({@code LayerHandlers1201}): what it passes on becomes the game's object again,
 * and what the game returns becomes the layer's.
 */
public final class LayerOperations1201 {
    private LayerOperations1201() {}

    public static Operation<Object> layer(Operation<Object> game) {
        return args -> {
            Object[] passed = args.clone();
            for (int i = 0; i < passed.length; i++) {
                if (passed[i] instanceof LegacyEnchantment e) passed[i] = LegacyEnchantments.vanillaOf(e);
            }
            Object result = game.call(passed);
            return result instanceof net.minecraft.world.item.enchantment.Enchantment e ? LegacyEnchantments.legacyOf(e) : result;
        };
    }
}
