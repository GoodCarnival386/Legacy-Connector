package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * 1.20.1's {@code Player.findRespawnPositionAndUseSpawnBlock} (static, a position), put back for mods' hooks: 1.21.1 has it private in
 * {@code ServerPlayer} with a view angle beside the position. The game's own search runs inside the old method; what a hook answers instead counts.
 */
public final class LegacyRespawn {
    /** Implemented by every player: calls the old static method. */
    public interface Finder {
        Optional<Vec3> lc$findRespawnOf(ServerLevel level, BlockPos pos, float angle, boolean forced, boolean keepInventory);
    }

    /** The game's search that the old method stands for, and what it found. */
    private static final class Search {
        final Supplier<Optional<ServerPlayer.RespawnPosAngle>> game;
        Optional<ServerPlayer.RespawnPosAngle> found = Optional.empty();

        Search(Supplier<Optional<ServerPlayer.RespawnPosAngle>> game) {
            this.game = game;
        }
    }

    private static final ThreadLocal<Search> SEARCH = new ThreadLocal<>();

    private LegacyRespawn() {}

    /** The game asks: through the old method and its hooks. */
    public static Optional<ServerPlayer.RespawnPosAngle> find(Finder player, ServerLevel level, BlockPos pos, float angle, boolean forced, boolean keepInventory,
            Supplier<Optional<ServerPlayer.RespawnPosAngle>> game) {
        Search outer = SEARCH.get();
        Search search = new Search(game);
        SEARCH.set(search);
        try {
            return answer(player.lc$findRespawnOf(level, pos, angle, forced, keepInventory), search.found, pos);
        } finally {
            if (outer == null) SEARCH.remove();
            else SEARCH.set(outer);
        }
    }

    /** The old answer with the game's angle, or for a position of a hook's own the angle towards the block. */
    static Optional<ServerPlayer.RespawnPosAngle> answer(Optional<Vec3> old, Optional<ServerPlayer.RespawnPosAngle> found, BlockPos pos) {
        if (old == null || old.isEmpty()) return Optional.empty();
        if (found.isPresent() && found.get().position().equals(old.get())) return found;
        return Optional.of(ServerPlayer.RespawnPosAngle.of(old.get(), pos));
    }

    /** The body of the old method. */
    public static Optional<Vec3> vanilla(ServerLevel level, BlockPos pos, float angle, boolean forced, boolean keepInventory) {
        Search search = SEARCH.get();
        if (search == null) return Round2Compat.findRespawnPosition(level, pos, angle, forced, keepInventory);
        search.found = search.game.get();
        return search.found.map(ServerPlayer.RespawnPosAngle::position);
    }
}
