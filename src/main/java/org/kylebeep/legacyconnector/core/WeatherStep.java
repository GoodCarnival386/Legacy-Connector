package org.kylebeep.legacyconnector.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * The weather step of a dimension belonged to its provider: {@code World.updateWeather} did nothing but call {@code provider.updateWeather()}, whose base
 * method ran the game's step ({@code World.updateWeatherBody}). A mod's dimension with a method of its own has the weather that method makes, and none when it
 * is empty. {@code ServerLevel.advanceWeatherCycle} asks here; what follows its step (telling the players) stays, as it did in 1.7.10 and 1.12.2. The start
 * of the weather when a world loads ({@code calculateInitialWeather}) is the provider's in the same way.
 */
public final class WeatherStep {
    /** One legacy version's dimensions. */
    public interface Own {
        /** Runs the dimension's own step; false when it has none. */
        boolean step(ServerLevel level);

        /** Runs the dimension's own start of the weather, from clear sky; does nothing when it has none. */
        void start(ServerLevel level);
    }

    /** Implemented by {@link ServerLevel} (mixin). */
    public interface Stepper {
        void legacyconnector$weatherStep();
    }

    private static final List<Own> OWN = new CopyOnWriteArrayList<>();
    /** The level whose game step runs because it was asked for ({@link #run}). */
    private static final ThreadLocal<Level> ASKED = new ThreadLocal<>();

    private WeatherStep() {}

    public static void register(net.neoforged.bus.api.IEventBus gameBus, Own own) {
        OWN.add(own);
        // after the dimension has its weather data and its generator (HIGHEST), before the mods hear of the world
        gameBus.addListener(net.neoforged.bus.api.EventPriority.HIGH, (LevelEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel level) own.start(level);
        });
    }

    /** Whether the level's dimension made this tick's weather itself. */
    public static boolean done(ServerLevel level) {
        if (ASKED.get() == level) return false;
        for (Own own : OWN) if (own.step(level)) return true;
        return false;
    }

    /** The game's own step ({@code updateWeatherBody}); nothing on a client, as there. */
    public static void run(Level level) {
        if (!(level instanceof Stepper stepper) || ASKED.get() != null) return;
        ASKED.set(level);
        try {
            stepper.legacyconnector$weatherStep();
        } finally {
            ASKED.remove();
        }
    }

    /** The strengths follow the saved weather at once ({@code calculateInitialWeatherBody}). */
    public static void startFromData(Level level) {
        if (level == null) return;
        level.setRainLevel(level.getLevelData().isRaining() ? 1.0F : 0.0F);
        level.setThunderLevel(level.getLevelData().isThundering() ? 1.0F : 0.0F);
    }

    /** Before a dimension's own start: a new world of the old game had clear sky. */
    public static void clear(Level level) {
        level.setRainLevel(0.0F);
        level.setThunderLevel(0.0F);
    }
}
