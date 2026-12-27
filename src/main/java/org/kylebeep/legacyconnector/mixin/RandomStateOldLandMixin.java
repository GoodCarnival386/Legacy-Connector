package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.levelgen.RandomState;
import org.kylebeep.legacyconnector.core.worldgen.OldLand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** A level's random state knows the land old mods shape in it ({@link OldLand}). */
@Mixin(RandomState.class)
public abstract class RandomStateOldLandMixin implements OldLand.Keeper {
    @Unique
    private volatile OldLand.Land legacyconnector$land;

    @Override
    public OldLand.Land legacyconnector$oldLand() {
        return legacyconnector$land;
    }

    @Override
    public void legacyconnector$oldLand(OldLand.Land land) {
        legacyconnector$land = land;
    }
}
