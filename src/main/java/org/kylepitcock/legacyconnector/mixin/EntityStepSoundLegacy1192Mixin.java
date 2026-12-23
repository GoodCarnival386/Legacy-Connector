package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyStepSound1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** 1.19.2's look at the block above in {@code Entity.playStepSound}, for hooks at that call; the sound itself stays 1.21.1's. */
@Mixin(value = Entity.class, priority = 100)
public abstract class EntityStepSoundLegacy1192Mixin implements LegacyStepSound1192 {
    @Unique
    private static byte legacyconnector$stepPath;
    /** What {@code lc$stepSound} was left with; null when a hook cancelled it. */
    @Unique
    private BlockState legacyconnector$stepState;

    @Shadow
    public abstract Level level();

    private void lc$stepSound(BlockPos pos, BlockState state) {
        BlockState above = this.level().getBlockState(pos.above());
        this.legacyconnector$stepState = state;
    }

    @Override
    public BlockState legacyconnector$askStepSound(BlockPos pos, BlockState state) {
        byte b = legacyconnector$stepPath;
        if (b == 0) legacyconnector$stepPath = b = LegacyHookTargets.hooked("net/minecraft/world/entity/Entity", "lc$stepSound",
                "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V") ? (byte) 2 : (byte) 1;
        // 1.19.2 returned for a liquid before it looked up
        if (b == 1 || state.liquid()) return state;
        this.legacyconnector$stepState = null;
        lc$stepSound(pos, state);
        BlockState asked = this.legacyconnector$stepState;
        this.legacyconnector$stepState = null;
        return asked;
    }

    @WrapMethod(method = "playStepSound")
    private void legacyconnector$oldStep(BlockPos pos, BlockState state, Operation<Void> original) {
        // a player asked in Player.playStepSound, with the block it stands on
        BlockState asked = (Object) this instanceof Player ? state : legacyconnector$askStepSound(pos, state);
        if (asked != null) original.call(pos, asked);
    }
}
