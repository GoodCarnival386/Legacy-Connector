package org.kylebeep.legacyconnector.core;

import com.mojang.authlib.GameProfile;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.util.thread.EffectiveSide;
import net.neoforged.neoforge.common.util.LogicalSidedProvider;

/**
 * {@code TileEntitySkull.updateGameProfile(profile)} of 1.8 to 1.16.5: a profile with its skin. The old game waited for the answer of the session server;
 * 1.21.1 only answers later. Mods ask once and keep what they got (BuildCraft's owner ledger, for which the player's face stayed a flat magenta square),
 * so a profile that is handed out without its skin gets the skin as soon as the answer is there.
 */
public final class FilledProfiles {
    private static final String TEXTURES = "textures";

    private FilledProfiles() {}

    public static GameProfile of(GameProfile input) {
        LogicalSide side = EffectiveSide.get(); // the profile is read on the asking side's thread, so it is filled there
        return of(input, SkullBlockEntity::fetchGameProfile, task -> LogicalSidedProvider.WORKQUEUE.get(side).execute(task));
    }

    static GameProfile of(GameProfile input, Function<String, CompletableFuture<Optional<GameProfile>>> lookup, Executor later) {
        if (input == null || input.getName() == null || input.getName().isBlank() || input.getProperties().containsKey(TEXTURES)) return input;
        try {
            var answer = lookup.apply(input.getName());
            if (answer.isDone()) return answer.getNow(Optional.empty()).orElse(input);
            answer.thenAccept(found -> found.ifPresent(filled -> later.execute(() -> fill(input, filled))));
        } catch (RuntimeException e) {
            // no profile cache yet, or the lookup failed: the profile as it is
        }
        return input;
    }

    private static void fill(GameProfile target, GameProfile filled) {
        if (!target.getProperties().containsKey(TEXTURES)) target.getProperties().putAll(TEXTURES, filled.getProperties().get(TEXTURES));
    }
}
