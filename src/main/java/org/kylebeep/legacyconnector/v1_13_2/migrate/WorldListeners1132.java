package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/**
 * The world listeners of 1.13.2 mods ({@link WorldListener1132}). A level keeps its own ({@code LevelListeners1132Mixin}), as 1.13's world did, so they go with it;
 * the levels tell them by mixins ({@code ServerLevelListeners1132Mixin}, {@code ClientLevelListeners1132Mixin}) and NeoForge's entity events.
 */
public final class WorldListeners1132 {
    private WorldListeners1132() {}

    /** On every level while a 1.13.2 mod is present. */
    public interface OfLevel {
        /** The level's listeners: a list that may change while it is walked. */
        List<WorldListener1132> legacyconnector$listeners();
    }

    /** {@code world.addEventListener(listener)}. */
    public static void add(Level level, WorldListener1132 listener) {
        if (listener != null) ((OfLevel) level).legacyconnector$listeners().add(listener);
    }

    /** {@code world.removeEventListener(listener)}. */
    public static void remove(Level level, WorldListener1132 listener) {
        ((OfLevel) level).legacyconnector$listeners().remove(listener);
    }

    /** Tells every listener of the level. */
    public static void tell(Object level, Consumer<WorldListener1132> event) {
        if (!(level instanceof OfLevel own)) return;
        for (WorldListener1132 listener : own.legacyconnector$listeners()) event.accept(listener);
    }

    /** 1.13 told the listeners after Forge's join event let the entity in. */
    public static void onJoin(EntityJoinLevelEvent event) {
        tell(event.getLevel(), l -> l.func_72703_a(event.getEntity()));
    }

    public static void onLeave(EntityLeaveLevelEvent event) {
        tell(event.getLevel(), l -> l.func_72709_b(event.getEntity()));
    }
}
