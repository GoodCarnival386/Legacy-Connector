package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/**
 * Tells old mods of what a level lets be heard and seen: sounds, effects, the cracks of a block. 1.7.10 and 1.12.2 told their world listeners of all of it,
 * whoever caused it, and asked {@code PlaySoundAtEntityEvent} first; a sound that was refused reached no listener. Blocks: {@link BlockChangeTells}.
 */
public final class LevelTells {
    private LevelTells() {}

    /** One version's way to its listeners. */
    public interface Teller {
        /** {@code name}: what the old mod that plays it calls the sound, or null. {@code speaker}: the entity that makes it, where that is known. */
        void sound(Level level, Player except, Entity speaker, double x, double y, double z, PlayLevelSoundEvent sound, String name);

        void effect(Level level, Player except, int type, BlockPos pos, int data);

        /** An effect every player hears. */
        void broadcast(Level level, int type, BlockPos pos, int data);

        void cracks(Level level, int breaker, BlockPos pos, int progress);
    }

    /** One version's {@code PlaySoundAtEntityEvent}, for the sounds the game plays at a place; {@code PlayLevelSoundEvent.AtEntity} has its own listener. */
    public interface Asker {
        boolean wanted();

        /** May change or cancel {@code sound}; answers the old name it has now, or null. */
        String ask(Player except, Entity speaker, PlayLevelSoundEvent sound, String name);
    }

    /** Empty until a mod adds its first listener. */
    private static volatile Teller[] tellers = {};
    private static volatile Asker[] askers = {};

    /** The versions whose listeners were told already of what this thread does. */
    private static final ThreadLocal<ArrayList<Teller>> TOLD = ThreadLocal.withInitial(ArrayList::new);
    private static final ThreadLocal<Call> CALL = new ThreadLocal<>();

    /** Somebody plays one sound: what the level is not told about it. */
    private static final class Call {
        final Entity speaker;
        final String name;
        boolean reached;

        Call(Entity speaker, String name) {
            this.speaker = speaker;
            this.name = name;
        }
    }

    /** A version has a listener from now on; {@code teller} is the same object each time. */
    public static synchronized void listen(Teller teller) {
        if (Arrays.asList(tellers).contains(teller)) return;
        Teller[] more = Arrays.copyOf(tellers, tellers.length + 1);
        more[tellers.length] = teller;
        tellers = more;
    }

    public static synchronized void asks(Asker asker) {
        if (Arrays.asList(askers).contains(asker)) return;
        Asker[] more = Arrays.copyOf(askers, askers.length + 1);
        more[askers.length] = asker;
        askers = more;
    }

    /** Whether anybody would hear of a sound: asked for every one, so it only looks. */
    public static boolean heard() {
        if (tellers.length > 0) return true;
        for (Asker asker : askers) if (asker.wanted()) return true;
        return false;
    }

    /** Plays a sound with what is known of it. False when it did not come through a level's {@code playSeededSound}: the caller tells its listeners itself. */
    public static boolean playing(Entity speaker, String name, Runnable play) {
        if (!heard()) {
            play.run();
            return true;
        }
        Call before = CALL.get(), call = new Call(speaker, name);
        CALL.set(call);
        try {
            play.run();
        } finally {
            if (before == null) CALL.remove();
            else CALL.set(before);
        }
        return call.reached;
    }

    /** A level is about to play a sound and has asked today's event. {@code at}: the entity it follows, null for a sound at a place. */
    public static <E extends PlayLevelSoundEvent> E sound(Level level, Player except, Entity at, double x, double y, double z, E sound) {
        if (!heard() || !onItsThread(level)) return sound;
        Entity speaker = at;
        String name = null;
        Call call = CALL.get();
        if (call != null && !call.reached) { // the first one is the caller's; what a listener plays meanwhile is another
            call.reached = true;
            if (speaker == null) speaker = call.speaker;
            name = call.name;
        }
        if (at == null) {
            for (Asker asker : askers) {
                if (sound.isCanceled() || sound.getSound() == null) return sound;
                if (asker.wanted()) name = asker.ask(except, speaker, sound, name);
            }
        }
        if (sound.isCanceled() || sound.getSound() == null) return sound;
        for (Teller teller : tellers) if (!TOLD.get().contains(teller)) teller.sound(level, except, speaker, x, y, z, sound, name);
        return sound;
    }

    public static void effect(Level level, Player except, int type, BlockPos pos, int data) {
        if (tellers.length == 0 || !onItsThread(level)) return;
        for (Teller teller : tellers) if (!TOLD.get().contains(teller)) teller.effect(level, except, type, pos, data);
    }

    public static void broadcast(Level level, int type, BlockPos pos, int data) {
        if (tellers.length == 0 || !onItsThread(level)) return;
        for (Teller teller : tellers) if (!TOLD.get().contains(teller)) teller.broadcast(level, type, pos, data);
    }

    public static void cracks(Level level, int breaker, BlockPos pos, int progress) {
        if (tellers.length == 0 || !onItsThread(level)) return;
        for (Teller teller : tellers) if (!TOLD.get().contains(teller)) teller.cracks(level, breaker, pos, progress);
    }

    /** Runs what the caller has told the listeners of {@code by} of itself. */
    public static void told(Teller by, Runnable done) {
        if (tellers.length == 0) {
            done.run();
            return;
        }
        var told = TOLD.get();
        told.add(by);
        try {
            done.run();
        } finally {
            told.remove(told.size() - 1);
        }
    }

    /** Listeners and event handlers live on their level's thread; generation workers play sounds too. */
    private static boolean onItsThread(Level level) {
        if (level instanceof ServerLevel server) return server.getServer().isSameThread();
        return level.isClientSide() && net.minecraft.client.Minecraft.getInstance().isSameThread();
    }
}
