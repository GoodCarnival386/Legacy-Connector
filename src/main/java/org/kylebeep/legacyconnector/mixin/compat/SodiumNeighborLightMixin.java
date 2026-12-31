package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_12_2.bridge.NeighborLight1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PACK COMPAT (Sodium, mod id "sodium"): Sodium notes the light of a block that cannot be seen through as 0 and does not ask the game for it. A hosted 1.12.2
 * block that uses its neighbours' brightness is drawn in theirs ({@link NeighborLight1122}); without this, its faces that lie inside the block are black.
 * The block still counts as solid for everything else. Does nothing without Sodium.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.model.light.data.LightDataAccess", remap = false)
public abstract class SodiumNeighborLightMixin {
    @Shadow(remap = false)
    public abstract BlockAndTintGetter getLevel();

    @Shadow(remap = false)
    public static int packBL(int light) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    public static int packSL(int light) {
        throw new AssertionError();
    }

    @ModifyReturnValue(method = "compute(III)I", at = @At("RETURN"), remap = false, require = 0)
    private int legacyconnector$neighborLight(int word, int x, int y, int z, @Local BlockState state) {
        if (!NeighborLight1122.asks(state)) return word;
        int light = NeighborLight1122.whereSolid(getLevel(), state, new BlockPos(x, y, z));
        // both fields are 0 here: nothing was asked
        return light < 0 ? word : word | packBL(LightTexture.block(light)) | packSL(LightTexture.sky(light));
    }
}
