package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import legacyconnector.v1_20_1.ForgeApi1201;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Forge 36 API whose signature Forge 37 changed (forward stage A1, {@code forward/1.16.5/forge-call-rewrites.tsv}); the calls go on to the 1.20.1
 * layer's own adapters.
 */
public final class Forge1165 {
    private Forge1165() {}

    /** Forge 36 {@code registerConfig(Type, ForgeConfigSpec)}: Forge 37 took any {@code IConfigSpec}. */
    public static void registerConfig(ModLoadingContext ctx, ModConfig.Type type, ModConfigSpec spec) {
        ForgeApi1201.registerConfig(ctx, type, spec);
    }

    public static void registerConfig(ModLoadingContext ctx, ModConfig.Type type, ModConfigSpec spec, String fileName) {
        ForgeApi1201.registerConfig(ctx, type, spec, fileName);
    }

    /** Forge 36 {@code ModConfig.getSpec()} answered the {@code ForgeConfigSpec} (Forge 37: {@code IConfigSpec}). */
    public static ModConfigSpec getSpec(ModConfig config) {
        return (ModConfigSpec) config.getSpec();
    }
}
