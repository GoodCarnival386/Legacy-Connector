package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import legacyconnector.v1_6_4.net.minecraft.client.audio.SoundPool;
import org.junit.jupiter.api.Test;

/** {@code Minecraft.installResource}: the first folder of the path names the pool, and 1.3 to 1.5.2 called the effects "sound3". */
class InstallResourceTest {
    private static void install(String path) {
        Redirects125.installResource(null, path, new File("installresource.ogg"));
    }

    @Test
    void everyEffectsFolderFillsTheSoundPool() {
        install("sound3/irt/gun_active_1.ogg");
        install("newsound/irt/new.ogg");
        install("sound/irt/old.ogg");
        var urls = SoundPool.SOUNDS.mcc$urlsByEvent();
        assertTrue(urls.containsKey("irt.gun_active_"));
        assertTrue(urls.containsKey("irt.new"));
        assertTrue(urls.containsKey("irt.old"));
    }

    @Test
    void recordsAndMusicHaveTheirOwnPools() {
        install("streaming/irt/record.ogg");
        install("newmusic/irt/theme.ogg");
        install("title/irt/logo.png");
        assertTrue(SoundPool.STREAMING.names().contains("irt/record.ogg"));
        assertTrue(SoundPool.MUSIC.names().contains("irt/theme.ogg"));
        assertFalse(SoundPool.SOUNDS.names().stream().anyMatch(n -> n.endsWith("logo.png") || n.endsWith("record.ogg")));
    }
}
