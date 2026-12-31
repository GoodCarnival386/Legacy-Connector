package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Proxy;
import java.util.Set;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforgespi.language.IModInfo;
import org.junit.jupiter.api.Test;

/** ATM7 run 84: a legacy mod's server config value read while the first data packs load (Thermal's trade handler) answers its default. */
class EarlyServerConfigs1201Test {
    @org.junit.jupiter.api.BeforeAll
    static void paths(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) {
        // ConfigTracker's static init resolves the config folder
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(dir);
    }

    @Test
    void aLegacyModsServerConfigHoldsItsDefaultsBeforeTheWorldLoads() {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ModConfigSpec.BooleanValue trades = b.define("enableVillagerTrades", true);
        ModConfigSpec.IntValue range = b.worldRestart().defineInRange("range", 7, 0, 64);
        ModConfigSpec spec = b.build();
        ConfigTracker.INSTANCE.registerConfig(ModConfig.Type.SERVER, spec, container("lcearlycfgtest"));

        assertThrows(IllegalStateException.class, trades::get, "NeoForge throws before the config loads (the mixin is not applied in tests)");
        EarlyServerConfigs1201.preload(Set.of("someothermod"));
        assertThrows(IllegalStateException.class, trades::get, "no legacy mod has a server config: nothing is loaded");

        EarlyServerConfigs1201.preload(Set.of("lcearlycfgtest"));
        assertEquals(true, trades.get());
        assertEquals(7, range.get());
        // the world's files open next: the defaults go first, so the open does not warn that the config was already loaded
        ModConfig config = FacadeCompat.configSets(null).get(ModConfig.Type.SERVER).stream().filter(c -> c.getModId().equals("lcearlycfgtest")).findFirst()
                .orElseThrow();
        EarlyServerConfigs1201.beforeWorldConfigs();
        org.junit.jupiter.api.Assertions.assertNull(config.getLoadedConfig());
        EarlyServerConfigs1201.afterWorldConfigs();
        ConfigTracker.INSTANCE.unloadConfigs(ModConfig.Type.SERVER);
    }

    /** Forge kept a server config in the world; the world gets its file before NeoForge looks where to read. */
    @Test
    void theWorldGetsTheFilesOfLegacyMods(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Path configs = java.nio.file.Files.createDirectories(dir.resolve("config")), first = dir.resolve("first/serverconfig"), second = dir.resolve("second/serverconfig");
        ModConfig config = null;
        for (String id : new String[] {"lcworldcfgtest", "amodernmod"}) {
            ModConfigSpec.Builder b = new ModConfigSpec.Builder();
            b.defineInRange("range", 7, 0, 64);
            ConfigTracker.INSTANCE.registerConfig(ModConfig.Type.SERVER, b.build(), container(id), id + "/rules-server.toml");
            if (config == null) config = FacadeCompat.configSets(null).get(ModConfig.Type.SERVER).stream().filter(c -> c.getModId().equals(id)).findFirst().orElseThrow();
        }
        var base = ConfigTracker.class.getDeclaredMethod("resolveBasePath", ModConfig.class, java.nio.file.Path.class, java.nio.file.Path.class);
        base.setAccessible(true);
        assertEquals(configs, base.invoke(null, config, configs, first), "NeoForge alone reads the config folder");
        EarlyServerConfigs1201.intoWorld(configs, first, Set.of("lcworldcfgtest"));
        java.nio.file.Path file = first.resolve("lcworldcfgtest/rules-server.toml");
        assertEquals(true, java.nio.file.Files.readString(file).contains("range = 7"));
        assertEquals(first, base.invoke(null, config, configs, first));
        assertEquals(false, java.nio.file.Files.exists(first.resolve("amodernmod")), "a modern mod's stays where NeoForge has it");
        // settings made in the config folder come along, and a world's own file is never written over
        java.nio.file.Files.createDirectories(configs.resolve("lcworldcfgtest"));
        java.nio.file.Files.writeString(configs.resolve("lcworldcfgtest/rules-server.toml"), "range = 9");
        java.nio.file.Files.writeString(file, "range = 3");
        EarlyServerConfigs1201.intoWorld(configs, first, Set.of("lcworldcfgtest"));
        EarlyServerConfigs1201.intoWorld(configs, second, Set.of("lcworldcfgtest"));
        assertEquals("range = 3", java.nio.file.Files.readString(file));
        assertEquals("range = 9", java.nio.file.Files.readString(second.resolve("lcworldcfgtest/rules-server.toml")));
    }

    private static ModContainer container(String id) {
        IModInfo info = (IModInfo) Proxy.newProxyInstance(IModInfo.class.getClassLoader(), new Class<?>[] {IModInfo.class}, (p, m, a) -> switch (m.getName()) {
            case "getModId", "getNamespace", "getDisplayName" -> id;
            case "toString" -> id;
            case "hashCode" -> System.identityHashCode(p);
            case "equals" -> p == a[0];
            default -> m.getReturnType() == boolean.class ? false : m.getReturnType() == java.util.List.class ? java.util.List.of()
                    : m.getReturnType() == java.util.Map.class ? java.util.Map.of() : m.getReturnType() == java.util.Optional.class ? java.util.Optional.empty() : null;
        });
        return new ModContainer(info) {
            @Override
            public IEventBus getEventBus() {
                return BusBuilder.builder().build();
            }
        };
    }
}
