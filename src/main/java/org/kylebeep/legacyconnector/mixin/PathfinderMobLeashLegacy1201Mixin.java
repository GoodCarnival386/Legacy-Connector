package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyLeash;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code PathfinderMob.tickLeash()} for mods' hooks (E and M rows; {@link LegacyLeash}): hooks after its {@code super.tickLeash()} (an A row)
 * cancel the pull. Applied before mods' mixins (priority).
 */
@Mixin(value = PathfinderMob.class, priority = 100)
public abstract class PathfinderMobLeashLegacy1201Mixin implements LegacyLeash.Pull {
    @Override
    public void lc$leashPull() {
        ((LegacyLeash.Ends) this).lc$leashEnds();
        LegacyLeash.pull((Mob) (Object) this);
    }
}
