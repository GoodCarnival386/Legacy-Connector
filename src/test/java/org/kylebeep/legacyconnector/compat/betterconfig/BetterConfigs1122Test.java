package org.kylebeep.legacyconnector.compat.betterconfig;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import meldexun.betterconfig.ConfigManager;
import org.junit.jupiter.api.Test;

/** The library gets the calls its coremod puts into Forge's loader: its set-up once, then each mod's classes and the file of that mod. */
class BetterConfigs1122Test {
    static class Settings {}

    @Test
    void theLibraryIsCalledAsFromForgesLoader() {
        var loader = getClass().getClassLoader();
        BetterConfigs1122.sync("plain", List.of(), loader);
        assertEquals(List.of(), ConfigManager.CALLS);
        BetterConfigs1122.sync("one", List.of(Settings.class.getName()), loader);
        BetterConfigs1122.sync("broken", List.of(Settings.class.getName()), loader); // reported, the other mods go on
        BetterConfigs1122.sync("two", List.of(Settings.class.getName()), loader);
        assertEquals(List.of("init", "register Settings", "sync one", "register Settings", "sync broken", "register Settings", "sync two"), ConfigManager.CALLS);
    }
}
