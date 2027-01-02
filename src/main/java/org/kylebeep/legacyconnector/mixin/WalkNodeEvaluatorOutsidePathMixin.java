package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Up to 1.16 the node type of a mob was asked with the mob as an argument, and a navigation asked it at any time (its own check of a straight line to the
 * next node). 1.21.1's evaluator reads its own mob and footprint, which it has only between {@code prepare} and {@code done}: asked outside a search it
 * threw (NullPointerException, {@code NodeEvaluator.mob}). Here it borrows the asked mob and its footprint for the call.
 */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorOutsidePathMixin extends net.minecraft.world.level.pathfinder.NodeEvaluator {
    @WrapMethod(method = "getPathTypeOfMob(Lnet/minecraft/world/level/pathfinder/PathfindingContext;IIILnet/minecraft/world/entity/Mob;)Lnet/minecraft/world/level/pathfinder/PathType;")
    private PathType legacyconnector$outsideASearch(PathfindingContext context, int x, int y, int z, Mob asked, Operation<PathType> original) {
        if (this.mob != null || asked == null) return original.call(context, x, y, z, asked);
        int width = this.entityWidth;
        int height = this.entityHeight;
        int depth = this.entityDepth;
        this.mob = asked;
        this.entityWidth = Mth.floor(asked.getBbWidth() + 1.0F);
        this.entityHeight = Mth.floor(asked.getBbHeight() + 1.0F);
        this.entityDepth = Mth.floor(asked.getBbWidth() + 1.0F);
        try {
            return original.call(context, x, y, z, asked);
        } finally {
            this.mob = null;
            this.entityWidth = width;
            this.entityHeight = height;
            this.entityDepth = depth;
        }
    }
}
