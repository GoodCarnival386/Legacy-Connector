package meldexun.betterconfig;

import java.util.ArrayList;
import java.util.List;

/** Stand-in for the library's class of this name: writes down the calls (BetterConfigs1122Test). */
public final class ConfigManager {
    public static final List<String> CALLS = new ArrayList<>();

    public static void register(Class<?> config) {
        CALLS.add("register " + config.getSimpleName());
    }

    public static void sync(String modid) {
        CALLS.add("sync " + modid);
        if (modid.equals("broken")) throw new IllegalStateException("cannot write");
    }
}
