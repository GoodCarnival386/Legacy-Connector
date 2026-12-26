package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_13_2.migrate.WorldListener1132;
import org.kylebeep.legacyconnector.v1_13_2.migrate.WorldListeners1132;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** The world listeners 1.13.2 mods add to a level ({@link WorldListeners1132}). Applied only with a 1.13.2 mod ({@code LegacyMixinPlugin}). */
@Mixin(Level.class)
public abstract class LevelListeners1132Mixin implements WorldListeners1132.OfLevel {
    // made on first use: a level's constructor may already change blocks
    @Unique
    private volatile List<WorldListener1132> legacyconnector$listeners;

    @Override
    public List<WorldListener1132> legacyconnector$listeners() {
        List<WorldListener1132> list = legacyconnector$listeners;
        if (list != null) return list;
        synchronized (this) {
            if (legacyconnector$listeners == null) legacyconnector$listeners = new CopyOnWriteArrayList<>();
            return legacyconnector$listeners;
        }
    }
}
