package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Mob;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyLeash;
import org.spongepowered.asm.mixin.Mixin;

/** 1.20.1's {@code Mob.tickLeash()} for mods' hooks (E and M rows; {@link LegacyLeash}). Applied before mods' mixins (priority). */
@Mixin(value = Mob.class, priority = 100)
public abstract class MobLeashLegacy1201Mixin implements LegacyLeash.Ends {
    @Override
    public void lc$leashEnds() {
        LegacyLeash.ends((Mob) (Object) this);
    }
}
