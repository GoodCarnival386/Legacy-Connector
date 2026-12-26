package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

/** A profile a mod asked to have filled gets its skin, also when the answer comes after the mod kept the profile. */
class FilledProfilesTest {
    private static final UUID ID = new UUID(1, 2);

    private static GameProfile withSkin() {
        GameProfile profile = new GameProfile(ID, "Owner");
        profile.getProperties().put("textures", new Property("textures", "skin"));
        return profile;
    }

    @Test
    void aLateAnswerFillsTheProfileTheModKept() {
        var answer = new CompletableFuture<Optional<GameProfile>>();
        List<Runnable> queue = new ArrayList<>();
        GameProfile kept = FilledProfiles.of(new GameProfile(ID, "Owner"), name -> answer, queue::add);
        assertFalse(kept.getProperties().containsKey("textures"));
        answer.complete(Optional.of(withSkin()));
        assertFalse(kept.getProperties().containsKey("textures"), "filled on the asking side's thread only");
        queue.forEach(Runnable::run);
        assertTrue(kept.getProperties().containsKey("textures"));
    }

    @Test
    void aKnownProfileIsAnsweredAtOnce() {
        GameProfile known = withSkin();
        assertSame(known, FilledProfiles.of(new GameProfile(ID, "Owner"), name -> CompletableFuture.completedFuture(Optional.of(known)), Runnable::run));
    }

    @Test
    void withoutAnAnswerTheProfileStays() {
        GameProfile input = new GameProfile(ID, "Owner");
        assertSame(input, FilledProfiles.of(input, name -> CompletableFuture.completedFuture(Optional.empty()), Runnable::run));
        assertSame(input, FilledProfiles.of(input, name -> {
            throw new IllegalStateException("no profile cache yet");
        }, Runnable::run));
        assertTrue(input.getProperties().isEmpty());
    }
}
