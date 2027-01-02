package org.kylebeep.legacyconnector.v1_16_5.migrate;

/** Forge 36 members mods need that NeoForge 1.21.1 lacks (found by the compatibility probe). */
public final class Probed1165 {
    private Probed1165() {}

    /** The one loader a mod file named: the first of the language loaders it requires now. */
    public static String modLoader(net.neoforged.fml.loading.moddiscovery.ModFileInfo file) {
        var loaders = file.requiredLanguageLoaders();
        return loaders.isEmpty() ? "" : loaders.getFirst().languageName();
    }

    /** Forge's selective reload of a few resource types: the game reloads its resource packs as a whole. */
    public static void refreshResources(net.minecraft.client.Minecraft minecraft, VanillaResourceType1165[] types) {
        minecraft.reloadResourcePacks();
    }

    /** Forge's {@code ForgeConfigSpec.configFormat()}: its configs are TOML files. */
    public static com.electronwill.nightconfig.core.ConfigFormat<?> configFormat(net.neoforged.neoforge.common.ModConfigSpec spec) {
        return com.electronwill.nightconfig.toml.TomlFormat.instance();
    }
}
