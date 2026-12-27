package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1's {@code ContainerOpenersCounter.getOpenCount(level, pos)}, which 1.21.1 replaced by the list of the players (mixin-targets.tsv E row): mods add
 * openers of their own to the number (a machine that holds a chest open). The periodic recheck asks it where 1.20.1 asked.
 */
@Mixin(value = ContainerOpenersCounter.class, priority = 100)
public abstract class ContainerOpenCountLegacy1201Mixin {
    @Shadow
    private List<Player> getPlayersWithContainerOpen(Level level, BlockPos pos) {
        throw new AssertionError();
    }

    private int getOpenCount(Level level, BlockPos pos) {
        return getPlayersWithContainerOpen(level, pos).size();
    }

    @WrapOperation(method = "recheckOpeners", at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"), require = 0)
    private int legacyconnector$openCount(List<?> players, Operation<Integer> original, @Local(argsOnly = true) Level level,
            @Local(argsOnly = true) BlockPos pos) {
        return getOpenCount(level, pos);
    }
}
