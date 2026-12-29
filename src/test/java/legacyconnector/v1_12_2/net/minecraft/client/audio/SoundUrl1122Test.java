package legacyconnector.v1_12_2.net.minecraft.client.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URL;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's sound addresses: {@code mcsounddomain:<namespace>:<path>}, opened through the resource manager. */
class SoundUrl1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aSoundsAddressNamesItsNamespaceAndPath() throws Exception {
        var method = SoundManager.class.getDeclaredMethod("getURLForSoundResource", ResourceLocation.class);
        method.setAccessible(true);
        URL url = (URL) method.invoke(null, new ResourceLocation("some_namespace", "sounds/a/b.ogg"));
        assertEquals("mcsounddomain", url.getProtocol());
        assertEquals("mcsounddomain:some_namespace:sounds/a/b.ogg", url.toString());
    }
}
