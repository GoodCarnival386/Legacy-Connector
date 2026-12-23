package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.server.packs.repository.RepositorySource;
import org.junit.jupiter.api.Test;

/** The sources a 1.19.2 mixin adds to {@code new PackRepository(type, sources...)}, on their way to 1.21.1's constructor. */
class PackSourceHooks1192Test {
    @Test
    void theGamesSourcesStayThemselvesAndTheModsAreAdded() {
        RepositorySource vanilla = consumer -> {};
        RepositorySource[] before = {vanilla};
        RepositorySource1192[] old = Packs1192.legacySources(before);
        AtomicReference<PackConstructor1192> given = new AtomicReference<>();
        RepositorySource1192[] answer = {old[0], (consumer, constructor) -> given.set(constructor)};
        RepositorySource[] after = Packs1192.modernSources(before, answer);
        assertEquals(2, after.length);
        assertSame(vanilla, after[0]);
        after[1].loadPacks(pack -> {});
        assertSame(PackConstructor1192.DEFAULT, given.get());
        assertSame(before, Packs1192.modernSources(before, null));
    }
}
