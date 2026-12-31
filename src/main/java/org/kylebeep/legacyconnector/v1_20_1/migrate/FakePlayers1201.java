package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.kylebeep.legacyconnector.v1_20_1.LoadGuard1201;

/**
 * Fake players of mods up to 1.20.1. NeoForge's {@code FakePlayer.startRiding} always refuses; Forge's had no such method, so a fake player sat down like any
 * player. The ones an old mod asked for or made, and the classes such mods derive, do so again ({@code FakePlayerSeats1201Mixin}); a new mod's own do not.
 * One a new mod shares with an old one (same level and profile) is the old mod's too.
 */
public final class FakePlayers1201 {
    private FakePlayers1201() {}

    /** What the mixin adds to every fake player. */
    public interface Seated {
        void legacyconnector$ofOldMod();
    }

    /** Whether a class of fake players is an old mod's; asked once per class. */
    private static final ClassValue<Boolean> OLD_CLASS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != FakePlayer.class && c != null; c = c.getSuperclass()) if (LoadGuard1201.hostedModOf(c) != null) return true;
            return false;
        }
    };

    public static boolean oldClass(Class<?> type) {
        return type != FakePlayer.class && OLD_CLASS.get(type);
    }

    public static FakePlayer ofOldMod(FakePlayer player) {
        if (player instanceof Seated s) s.legacyconnector$ofOldMod();
        return player;
    }

    /** {@code FakePlayerFactory.get(level, profile)}. */
    public static FakePlayer get(ServerLevel level, GameProfile profile) {
        return ofOldMod(FakePlayerFactory.get(level, profile));
    }

    /** {@code FakePlayerFactory.getMinecraft(level)}. */
    public static FakePlayer getMinecraft(ServerLevel level) {
        return ofOldMod(FakePlayerFactory.getMinecraft(level));
    }

    /** {@code new FakePlayer(level, profile)}. */
    public static FakePlayer made(ServerLevel level, GameProfile profile) {
        return ofOldMod(new FakePlayer(level, profile));
    }
}
